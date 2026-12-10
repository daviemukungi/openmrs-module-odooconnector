/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 * <p>
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.odooconnector.web.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.api.context.Context;
import org.openmrs.module.odooconnector.web.model.DrugStockInfo;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

/**
 * Looks up the available quantity and price for a drug from the external stock API:
 * GET {apiBaseUrl}{apiPath}/{drugUuid}?payment_type={paymentType}&amp;provider_id={providerId}
 *
 * Passing provider_id (the selected pharmacy, a moment.provider record — see
 * {@link PharmacyProviderService}) scopes both the warehouse-based quantity and the
 * price/pricelist to that provider; without it, price falls back to the Public Pricelist
 * (or NHIA Pricelist when payment_type=insurance). This is documented in
 * resources/moment-bahmni-addons.postman_collection.json ("Available Quantity by UUID").
 *
 * Example response:
 *   {"status": "success", "product": {"uuid": "...", "name": "..."}, "qty_available": 245.0,
 *    "price": 12.5, "pricelist": {"id": 4, "name": "Ridge Hospital Pricelist"}}
 *   {"status": "error", "error": "No product found for uuid '...'"}
 *
 * This service is informational only: any failure (network, timeout, malformed response,
 * "no product" from the API) is swallowed and reported back as a {@link DrugStockInfo}
 * carrying an error message, never as an exception. Callers must not use this to gate
 * prescribing or dispensing.
 */
@Service
public class DrugStockService {

	private static final Log log = LogFactory.getLog(DrugStockService.class);

	private static final String UNAVAILABLE_MESSAGE = "Stock information unavailable";

	private String getGlobalProperty(String key, String defaultValue) {
		String value = Context.getAdministrationService().getGlobalProperty(key);
		return (value != null && !value.trim().isEmpty()) ? value.trim() : defaultValue;
	}

	private String getApiBaseUrl() {
		return getGlobalProperty("odooconnector.stock.apiBaseUrl", "http://84.247.161.29:8069");
	}

	private String getApiPath() {
		return getGlobalProperty("odooconnector.stock.apiPath", "/api/available-quantity");
	}

	private String getPaymentType() {
		return getGlobalProperty("odooconnector.stock.paymentType", "cash");
	}

	private int getConnectTimeoutSeconds() {
		return parseIntOrDefault(getGlobalProperty("odooconnector.stock.connectTimeoutSeconds", "5"), 5);
	}

	private int getReadTimeoutSeconds() {
		return parseIntOrDefault(getGlobalProperty("odooconnector.stock.readTimeoutSeconds", "5"), 5);
	}

	private int parseIntOrDefault(String value, int defaultValue) {
		try {
			return Integer.parseInt(value);
		}
		catch (NumberFormatException e) {
			return defaultValue;
		}
	}

	public DrugStockInfo getAvailableQuantity(String drugUuid) {
		return getAvailableQuantity(drugUuid, null);
	}

	/**
	 * @param providerId optional id of the pharmacy (a moment.provider record, see
	 *            {@link PharmacyProviderService#getProviders()}) the drug stock should be charged
	 *            against. Resolves both the warehouse-scoped quantity and that provider's linked
	 *            pricelist/price.
	 */
	public DrugStockInfo getAvailableQuantity(String drugUuid, String providerId) {
		if (drugUuid == null || drugUuid.trim().isEmpty()) {
			return DrugStockInfo.unavailable(drugUuid, UNAVAILABLE_MESSAGE);
		}

		HttpUrl url = buildUrl(drugUuid.trim(), providerId);
		if (url == null) {
			log.warn("[DrugStock] Invalid odooconnector.stock.apiBaseUrl configured");
			return DrugStockInfo.unavailable(drugUuid, UNAVAILABLE_MESSAGE);
		}

		OkHttpClient client = new OkHttpClient.Builder()
		        .connectTimeout(getConnectTimeoutSeconds(), TimeUnit.SECONDS)
		        .readTimeout(getReadTimeoutSeconds(), TimeUnit.SECONDS)
		        .build();

		Request request = new Request.Builder().url(url).get().build();

		log.debug("[DrugStock] Fetching available quantity — drugUuid=" + drugUuid + " url=" + url);

		try (Response response = client.newCall(request).execute()) {
			String body = response.body() != null ? response.body().string() : "";

			if (!response.isSuccessful()) {
				log.warn("[DrugStock] Stock API returned HTTP " + response.code() + " for drugUuid=" + drugUuid
				        + " — " + body);
				return DrugStockInfo.unavailable(drugUuid, UNAVAILABLE_MESSAGE);
			}
			return parseResponse(body, drugUuid);
		}
		catch (IOException e) {
			log.warn("[DrugStock] Failed to fetch available quantity for drugUuid=" + drugUuid + " — "
			        + e.getMessage());
			return DrugStockInfo.unavailable(drugUuid, UNAVAILABLE_MESSAGE);
		}
	}

	HttpUrl buildUrl(String drugUuid, String providerId) {
		return buildUrl(getApiBaseUrl(), getApiPath(), getPaymentType(), drugUuid, providerId);
	}

	/**
	 * Pure URL-construction logic, kept free of Context/global-property lookups so it can be
	 * unit-tested without a running OpenMRS context.
	 */
	static HttpUrl buildUrl(String apiBaseUrl, String apiPath, String paymentType, String drugUuid,
	        String providerId) {
		HttpUrl baseUrl = HttpUrl.parse(apiBaseUrl);
		if (baseUrl == null) {
			return null;
		}

		HttpUrl.Builder urlBuilder = baseUrl.newBuilder();
		for (String segment : apiPath.split("/")) {
			if (!segment.isEmpty()) {
				urlBuilder.addPathSegment(segment);
			}
		}
		urlBuilder.addPathSegment(drugUuid).addQueryParameter("payment_type", paymentType);
		if (providerId != null && !providerId.trim().isEmpty()) {
			urlBuilder.addQueryParameter("provider_id", providerId.trim());
		}
		return urlBuilder.build();
	}

	/**
	 * Package-private so tests can exercise parsing without going over the network.
	 */
	DrugStockInfo parseResponse(String json, String drugUuid) {
		try {
			ObjectMapper mapper = new ObjectMapper();
			JsonNode root = mapper.readTree(json);

			if (!"success".equals(root.path("status").asText())) {
				log.warn("[DrugStock] Stock API responded with a non-success status for drugUuid=" + drugUuid
				        + " — " + root.path("error").asText(json));
				return DrugStockInfo.unavailable(drugUuid, UNAVAILABLE_MESSAGE);
			}

			JsonNode product = root.path("product");
			double quantity = root.path("qty_available").asDouble(0);

			DrugStockInfo info = new DrugStockInfo();
			info.setDrugUuid(product.path("uuid").asText(drugUuid));
			info.setDrugName(product.path("name").asText(null));
			info.setQuantityAvailable(quantity);
			info.setAvailable(quantity > 0);

			if (root.hasNonNull("price")) {
				info.setPrice(root.path("price").asDouble());
			}
			JsonNode pricelist = root.path("pricelist");
			if (pricelist.hasNonNull("name")) {
				info.setPricelistName(pricelist.path("name").asText());
			}
			return info;
		}
		catch (Exception e) {
			log.warn("[DrugStock] Could not parse stock API response for drugUuid=" + drugUuid + " — "
			        + e.getMessage());
			return DrugStockInfo.unavailable(drugUuid, UNAVAILABLE_MESSAGE);
		}
	}
}
