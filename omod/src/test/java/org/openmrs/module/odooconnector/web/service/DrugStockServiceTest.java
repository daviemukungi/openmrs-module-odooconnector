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
import org.openmrs.module.odooconnector.web.model.DrugStockInfo;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.Assert.assertThat;

/**
 * Unit test for the response-parsing and pre-flight logic in DrugStockService. It doesn't
 * extend BaseModuleContextSensitiveTest, thus it is run without the in-memory DB and Spring
 * context — the parts of the service that touch Context.getAdministrationService() (i.e. the
 * actual HTTP call) are exercised only by the null/blank-uuid short-circuit path, which never
 * reaches the Context.
 */
public class DrugStockServiceTest {

	private final DrugStockService service = new DrugStockService();

	private static final String DRUG_UUID = "5b33c979-2072-4596-9bd9-4bc186727250";

	@Test
	public void getAvailableQuantity_shouldReturnUnavailableForNullUuid() {
		DrugStockInfo info = service.getAvailableQuantity(null);

		assertThat(info.isAvailable(), is(false));
		assertThat(info.getQuantityAvailable(), is(0.0));
		assertThat(info.getError(), is("Stock information unavailable"));
	}

	@Test
	public void getAvailableQuantity_shouldReturnUnavailableForBlankUuid() {
		DrugStockInfo info = service.getAvailableQuantity("   ");

		assertThat(info.isAvailable(), is(false));
		assertThat(info.getError(), is("Stock information unavailable"));
	}

	@Test
	public void parseResponse_shouldReturnAvailableStockWhenQuantityPositive() {
		String json = "{\"status\": \"success\", \"product\": {\"product_id\": 357, "
		        + "\"name\": \"Ciprofloxacin 500 mg\", \"code\": \"Cpx\", \"uuid\": \"" + DRUG_UUID + "\"}, "
		        + "\"qty_available\": 245.0, \"virtual_available\": 245.0, \"price\": 0.0, \"quantity\": 1.0}";

		DrugStockInfo info = service.parseResponse(json, DRUG_UUID);

		assertThat(info.isAvailable(), is(true));
		assertThat(info.getQuantityAvailable(), closeTo(245.0, 0.0001));
		assertThat(info.getDrugUuid(), is(DRUG_UUID));
		assertThat(info.getDrugName(), is("Ciprofloxacin 500 mg"));
		assertThat(info.getError(), is((String) null));
	}

	@Test
	public void parseResponse_shouldExtractPriceAndPricelistWhenPresent() {
		String json = "{\"status\": \"success\", \"product\": {\"product_id\": 357, "
		        + "\"name\": \"Ciprofloxacin 500 mg\", \"uuid\": \"" + DRUG_UUID + "\"}, "
		        + "\"qty_available\": 245.0, \"price\": 12.5, \"quantity\": 1.0, "
		        + "\"pricelist\": {\"id\": 4, \"name\": \"Ridge Hospital Pricelist\"}}";

		DrugStockInfo info = service.parseResponse(json, DRUG_UUID);

		assertThat(info.getPrice(), is(12.5));
		assertThat(info.getPricelistName(), is("Ridge Hospital Pricelist"));
	}

	@Test
	public void parseResponse_shouldLeavePriceAndPricelistNullWhenAbsent() {
		String json = "{\"status\": \"success\", \"product\": {\"product_id\": 357, "
		        + "\"name\": \"Ciprofloxacin 500 mg\", \"uuid\": \"" + DRUG_UUID + "\"}, \"qty_available\": 0.0}";

		DrugStockInfo info = service.parseResponse(json, DRUG_UUID);

		assertThat(info.getPrice(), is((Double) null));
		assertThat(info.getPricelistName(), is((String) null));
	}

	@Test
	public void parseResponse_shouldReturnOutOfStockWhenQuantityIsZero() {
		String json = "{\"status\": \"success\", \"product\": {\"product_id\": 357, "
		        + "\"name\": \"Ciprofloxacin 500 mg\", \"uuid\": \"" + DRUG_UUID + "\"}, "
		        + "\"qty_available\": 0.0}";

		DrugStockInfo info = service.parseResponse(json, DRUG_UUID);

		assertThat(info.isAvailable(), is(false));
		assertThat(info.getQuantityAvailable(), is(0.0));
		assertThat(info.getError(), is((String) null));
	}

	@Test
	public void parseResponse_shouldReturnUnavailableWhenApiReturnsErrorStatus() {
		String json = "{\"error\": \"No product found for uuid '" + DRUG_UUID + "'\", \"status\": \"error\"}";

		DrugStockInfo info = service.parseResponse(json, DRUG_UUID);

		assertThat(info.isAvailable(), is(false));
		assertThat(info.getError(), is("Stock information unavailable"));
	}

	@Test
	public void parseResponse_shouldReturnUnavailableForMalformedJson() {
		DrugStockInfo info = service.parseResponse("not-json", DRUG_UUID);

		assertThat(info, is(notNullValue()));
		assertThat(info.isAvailable(), is(false));
		assertThat(info.getError(), is("Stock information unavailable"));
	}

	@Test
	public void buildUrl_shouldOmitProviderIdParamWhenNotProvided() {
		HttpUrl url = DrugStockService.buildUrl("http://156.67.24.33:8069", "/api/available-quantity", "cash",
		    DRUG_UUID, null);

		assertThat(url.toString(), is(
		    "http://156.67.24.33:8069/api/available-quantity/" + DRUG_UUID + "?payment_type=cash"));
	}

	@Test
	public void buildUrl_shouldOmitProviderIdParamWhenBlank() {
		HttpUrl url = DrugStockService.buildUrl("http://156.67.24.33:8069", "/api/available-quantity", "cash",
		    DRUG_UUID, "   ");

		assertThat(url.toString(), is(not(containsString("provider_id="))));
	}

	@Test
	public void buildUrl_shouldIncludeProviderIdParamWhenProvided() {
		HttpUrl url = DrugStockService.buildUrl("http://156.67.24.33:8069", "/api/available-quantity", "cash",
		    DRUG_UUID, "1");

		assertThat(url.toString(), is(
		    "http://156.67.24.33:8069/api/available-quantity/" + DRUG_UUID
		            + "?payment_type=cash&provider_id=1"));
	}

	@Test
	public void buildUrl_shouldReturnNullForInvalidBaseUrl() {
		HttpUrl url = DrugStockService.buildUrl("not a url", "/api/available-quantity", "cash", DRUG_UUID, null);

		assertThat(url, is((HttpUrl) null));
	}
}
