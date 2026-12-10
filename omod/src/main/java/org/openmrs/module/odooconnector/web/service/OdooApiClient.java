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
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Thin GET client for the Moment Odoo addon endpoints ({@code /api/stock/levels},
 * {@code /api/prices}, {@code /api/data/*}) documented in
 * resources/moment-bahmni-addons.postman_collection.json.
 *
 * Shares the odooconnector.stock.* global properties (base URL and timeouts) with
 * {@link DrugStockService} and {@link PharmacyProviderService}. Never throws: every failure
 * (bad URL, network error, non-2xx, non-JSON, {"status": "error"}) comes back as a
 * {@link Result} with {@link Result#getError()} set.
 */
@Service
public class OdooApiClient {

	private static final Log log = LogFactory.getLog(OdooApiClient.class);

	static final String UNREACHABLE_MESSAGE = "Odoo is unreachable";

	/** Outcome of a call: either the parsed JSON root ({"status": "success", ...}) or an error. */
	public static class Result {

		private final JsonNode root;

		private final String error;

		private final int httpStatus;

		private Result(JsonNode root, String error, int httpStatus) {
			this.root = root;
			this.error = error;
			this.httpStatus = httpStatus;
		}

		public static Result success(JsonNode root) {
			return new Result(root, null, 200);
		}

		public static Result error(String error, int httpStatus) {
			return new Result(null, error, httpStatus);
		}

		public JsonNode getRoot() {
			return root;
		}

		public String getError() {
			return error;
		}

		/** HTTP status Odoo answered with, or 502 when Odoo could not be reached/parsed. */
		public int getHttpStatus() {
			return httpStatus;
		}

		public boolean isSuccess() {
			return error == null;
		}
	}

	private String getGlobalProperty(String key, String defaultValue) {
		String value = Context.getAdministrationService().getGlobalProperty(key);
		return (value != null && !value.trim().isEmpty()) ? value.trim() : defaultValue;
	}

	String getApiBaseUrl() {
		return getGlobalProperty("odooconnector.stock.apiBaseUrl", "http://84.247.161.29:8069");
	}

	String getDefaultPaymentType() {
		return getGlobalProperty("odooconnector.stock.paymentType", "cash");
	}

	private int getTimeoutSeconds(String key) {
		try {
			return Integer.parseInt(getGlobalProperty(key, "5"));
		}
		catch (NumberFormatException e) {
			return 5;
		}
	}

	/**
	 * GET {apiBaseUrl}{path}?{params}. Blank parameter values are left out.
	 */
	public Result get(String path, Map<String, String> params) {
		HttpUrl url = buildUrl(getApiBaseUrl(), path, params);
		if (url == null) {
			log.warn("[OdooApi] Invalid odooconnector.stock.apiBaseUrl configured");
			return Result.error(UNREACHABLE_MESSAGE, 502);
		}

		OkHttpClient client = new OkHttpClient.Builder()
		        .connectTimeout(getTimeoutSeconds("odooconnector.stock.connectTimeoutSeconds"), TimeUnit.SECONDS)
		        .readTimeout(getTimeoutSeconds("odooconnector.stock.readTimeoutSeconds"), TimeUnit.SECONDS)
		        .build();
		Request request = new Request.Builder().url(url).get().build();
		log.debug("[OdooApi] GET " + url);

		try (Response response = client.newCall(request).execute()) {
			String body = response.body() != null ? response.body().string() : "";
			return parse(body, response.code());
		}
		catch (IOException e) {
			log.warn("[OdooApi] GET " + url + " failed — " + e.getMessage());
			return Result.error(UNREACHABLE_MESSAGE, 502);
		}
	}

	/**
	 * Pure URL construction, free of Context lookups so it can be unit-tested.
	 */
	static HttpUrl buildUrl(String apiBaseUrl, String path, Map<String, String> params) {
		HttpUrl baseUrl = apiBaseUrl == null ? null : HttpUrl.parse(apiBaseUrl);
		if (baseUrl == null) {
			return null;
		}
		HttpUrl.Builder builder = baseUrl.newBuilder();
		for (String segment : path.split("/")) {
			if (!segment.isEmpty()) {
				builder.addPathSegment(segment);
			}
		}
		if (params != null) {
			for (Map.Entry<String, String> param : params.entrySet()) {
				if (param.getValue() != null && !param.getValue().trim().isEmpty()) {
					builder.addQueryParameter(param.getKey(), param.getValue().trim());
				}
			}
		}
		return builder.build();
	}

	/**
	 * Turns Odoo's response into a Result. Odoo reports problems as {"status": "error",
	 * "error": "..."} (with HTTP 400/404/500); that message is passed through so callers can
	 * show it.
	 */
	static Result parse(String body, int httpCode) {
		JsonNode root;
		try {
			root = new ObjectMapper().readTree(body);
		}
		catch (Exception e) {
			root = null;
		}
		if (root == null || !root.isObject()) {
			log.warn("[OdooApi] Non-JSON response (HTTP " + httpCode + ")");
			return Result.error(UNREACHABLE_MESSAGE, 502);
		}
		if (httpCode >= 200 && httpCode < 300 && "success".equals(root.path("status").asText())) {
			return Result.success(root);
		}
		String message = root.path("error").asText("");
		if (message.isEmpty()) {
			message = "Odoo request failed";
		}
		int status = httpCode >= 400 && httpCode < 600 ? httpCode : 502;
		log.warn("[OdooApi] Odoo returned HTTP " + httpCode + " — " + message);
		return Result.error(message, status);
	}
}
