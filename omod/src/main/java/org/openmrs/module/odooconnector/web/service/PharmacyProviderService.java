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
import org.openmrs.module.odooconnector.web.model.PharmacyProvider;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Lists the pharmacies (Odoo {@code moment.provider} records) drug stock can be charged
 * against, from GET {apiBaseUrl}/api/data/providers — see
 * resources/moment-bahmni-addons.postman_collection.json ("api/data" &gt; "Providers").
 *
 * Used to populate the pharmacy dropdown on the Order Drug panel. Informational only: any
 * failure returns an empty list rather than throwing, so a down/misconfigured Odoo never blocks
 * prescribing — it just leaves the pharmacy dropdown empty.
 */
@Service
public class PharmacyProviderService {

	private static final Log log = LogFactory.getLog(PharmacyProviderService.class);

	private String getGlobalProperty(String key, String defaultValue) {
		String value = Context.getAdministrationService().getGlobalProperty(key);
		return (value != null && !value.trim().isEmpty()) ? value.trim() : defaultValue;
	}

	private String getApiBaseUrl() {
		return getGlobalProperty("odooconnector.stock.apiBaseUrl", "http://84.247.161.29:8069");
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

	public List<PharmacyProvider> getProviders() {
		HttpUrl baseUrl = HttpUrl.parse(getApiBaseUrl());
		if (baseUrl == null) {
			log.warn("[PharmacyProvider] Invalid odooconnector.stock.apiBaseUrl configured");
			return Collections.emptyList();
		}
		HttpUrl url = baseUrl.newBuilder().addPathSegment("api").addPathSegment("data").addPathSegment("providers")
		        .build();

		OkHttpClient client = new OkHttpClient.Builder()
		        .connectTimeout(getConnectTimeoutSeconds(), TimeUnit.SECONDS)
		        .readTimeout(getReadTimeoutSeconds(), TimeUnit.SECONDS)
		        .build();

		Request request = new Request.Builder().url(url).get().build();

		try (Response response = client.newCall(request).execute()) {
			String body = response.body() != null ? response.body().string() : "";
			if (!response.isSuccessful()) {
				log.warn("[PharmacyProvider] Providers API returned HTTP " + response.code() + " — " + body);
				return Collections.emptyList();
			}
			return parseResponse(body);
		}
		catch (IOException e) {
			log.warn("[PharmacyProvider] Failed to fetch providers — " + e.getMessage());
			return Collections.emptyList();
		}
	}

	/**
	 * Package-private so tests can exercise parsing without going over the network.
	 */
	List<PharmacyProvider> parseResponse(String json) {
		try {
			ObjectMapper mapper = new ObjectMapper();
			JsonNode root = mapper.readTree(json);

			if (!"success".equals(root.path("status").asText())) {
				log.warn("[PharmacyProvider] Providers API responded with a non-success status — " + json);
				return Collections.emptyList();
			}

			List<PharmacyProvider> providers = new ArrayList<>();
			for (JsonNode item : root.path("data")) {
				providers.add(new PharmacyProvider(item.path("id").isMissingNode() ? null : item.path("id").asInt(),
				        item.path("name").asText(null), item.path("provider_type").asText(null)));
			}
			return providers;
		}
		catch (Exception e) {
			log.warn("[PharmacyProvider] Could not parse providers response — " + e.getMessage());
			return Collections.emptyList();
		}
	}
}
