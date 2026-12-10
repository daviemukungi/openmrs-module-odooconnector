/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.odooconnector.web.service;

import okhttp3.HttpUrl;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;

public class OdooApiClientTest {

	@Test
	public void buildUrl_shouldAddPathAndSkipBlankParams() {
		Map<String, String> params = new LinkedHashMap<String, String>();
		params.put("product_codes", "Cpx,DEC");
		params.put("product_ids", null);
		params.put("warehouse_name", "  ");
		params.put("provider_name", " Osu Community Pharmacy ");

		HttpUrl url = OdooApiClient.buildUrl("http://84.247.161.29:8069", "/api/stock/levels", params);

		assertThat(url.toString(), is(
		    "http://84.247.161.29:8069/api/stock/levels?product_codes=Cpx%2CDEC&provider_name=Osu%20Community%20Pharmacy"));
	}

	@Test
	public void buildUrl_shouldReturnNullForInvalidBaseUrl() {
		assertThat(OdooApiClient.buildUrl("not a url", "/api/prices", null), is(nullValue()));
		assertThat(OdooApiClient.buildUrl(null, "/api/prices", null), is(nullValue()));
	}

	@Test
	public void parse_shouldReturnSuccessForSuccessStatus() {
		OdooApiClient.Result result = OdooApiClient.parse("{\"status\": \"success\", \"data\": {}}", 200);

		assertThat(result.isSuccess(), is(true));
		assertThat(result.getRoot().path("status").asText(), is("success"));
	}

	@Test
	public void parse_shouldPassThroughOdooErrorMessageAndStatus() {
		OdooApiClient.Result result = OdooApiClient.parse(
		    "{\"error\": \"Either 'product_codes' or 'product_ids' is required\", \"status\": \"error\"}", 400);

		assertThat(result.isSuccess(), is(false));
		assertThat(result.getError(), is("Either 'product_codes' or 'product_ids' is required"));
		assertThat(result.getHttpStatus(), is(400));
	}

	@Test
	public void parse_shouldTreatErrorStatusOn200AsBadGateway() {
		OdooApiClient.Result result = OdooApiClient.parse("{\"status\": \"error\", \"error\": \"boom\"}", 200);

		assertThat(result.getError(), is("boom"));
		assertThat(result.getHttpStatus(), is(502));
	}

	@Test
	public void parse_shouldTreatNonJsonAsUnreachable() {
		OdooApiClient.Result result = OdooApiClient.parse("<html>Bad Gateway</html>", 502);

		assertThat(result.getError(), is(OdooApiClient.UNREACHABLE_MESSAGE));
		assertThat(result.getHttpStatus(), is(502));
	}
}
