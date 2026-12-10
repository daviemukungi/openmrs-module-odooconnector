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

import org.junit.Test;
import org.openmrs.module.webservices.rest.SimpleObject;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.Assert.assertThat;

/**
 * Response mapping for StockLevelService and ProductPriceService, using response bodies
 * captured from the Moment Odoo server. Also checks the parameters each service sends, via a
 * stub OdooApiClient (no network, no OpenMRS context).
 */
public class StockLevelAndPriceServiceTest {

	private static final String STOCK_JSON = "{\"status\": \"success\", \"data\": {"
	        + "\"Cpx\": {\"product_id\": 357, \"name\": \"Ciprofloxacin 500 mg\", \"code\": \"Cpx\", "
	        + "\"qty_available\": 12.0, \"virtual_available\": 10.0}, "
	        + "\"DEC\": {\"product_id\": 271, \"name\": \"Diethylcarbamazine 50 mg\", \"code\": \"DEC\", "
	        + "\"qty_available\": 0.0, \"virtual_available\": 0.0}}, "
	        + "\"warehouse\": {\"id\": 2, \"name\": \"Osu Community Pharmacy Warehouse\"}}";

	private static final String PRICES_JSON = "{\"status\": \"success\", "
	        + "\"pricelist\": {\"id\": 3, \"name\": \"Osu Community Pharmacy Pricelist\"}, "
	        + "\"data\": {\"Cpx\": {\"product_id\": 357, \"name\": \"Ciprofloxacin 500 mg\", \"code\": false, "
	        + "\"price\": 4.5, \"quantity\": 2.0}}}";

	private static final String PRICELISTS_JSON = "{\"status\": \"success\", \"data\": ["
	        + "{\"id\": 1, \"name\": \"Public Pricelist\"}, {\"id\": 2, \"name\": \"NHIA Pricelist\"}]}";

	/** Records the last call and answers with a canned body. */
	private static class StubClient extends OdooApiClient {

		String path;

		Map<String, String> params;

		String body;

		int code = 200;

		@Override
		public Result get(String path, Map<String, String> params) {
			this.path = path;
			this.params = params;
			return parse(body, code);
		}

		@Override
		String getDefaultPaymentType() {
			return "cash";
		}
	}

	@Test
	public void getStockLevels_shouldMapProductsAndWarehouse() {
		StubClient client = new StubClient();
		client.body = STOCK_JSON;
		StockLevelService service = new StockLevelService();
		service.odooApiClient = client;

		SimpleObject result = service.getStockLevels("Cpx,DEC", null, null, null, null, "Osu Community Pharmacy");

		assertThat(client.path, is("/api/stock/levels"));
		assertThat(client.params.get("product_codes"), is("Cpx,DEC"));
		assertThat(client.params.get("provider_name"), is("Osu Community Pharmacy"));

		List<SimpleObject> items = result.get("results");
		assertThat(items.size(), is(2));
		assertThat(items.get(0).get("productId"), is((Object) 357));
		assertThat(items.get(0).get("code"), is((Object) "Cpx"));
		assertThat(items.get(0).get("qtyAvailable"), is((Object) 12.0));
		assertThat(items.get(0).get("virtualAvailable"), is((Object) 10.0));
		assertThat(items.get(0).get("available"), is((Object) true));
		assertThat(items.get(1).get("available"), is((Object) false));
		SimpleObject warehouse = result.get("warehouse");
		assertThat(warehouse.get("name"), is((Object) "Osu Community Pharmacy Warehouse"));
	}

	@Test
	public void getStockLevels_shouldOmitWarehouseWhenNotResolved() {
		SimpleObject result = StockLevelService.toResponse(OdooApiClient.parse(
		    "{\"status\": \"success\", \"data\": {}}", 200));

		assertThat(result, not(hasKey("warehouse")));
		assertThat(((List<?>) result.get("results")).size(), is(0));
	}

	@Test
	public void getStockLevels_shouldReturnErrorWithStatus() {
		SimpleObject result = StockLevelService.toResponse(OdooApiClient.parse(
		    "{\"error\": \"Either 'product_codes' or 'product_ids' is required\", \"status\": \"error\"}", 400));

		assertThat(result.get("error"), is((Object) "Either 'product_codes' or 'product_ids' is required"));
		assertThat(result.get("httpStatus"), is((Object) 400));
	}

	@Test
	public void getPrices_shouldMapPricelistAndProducts() {
		StubClient client = new StubClient();
		client.body = PRICES_JSON;
		ProductPriceService service = new ProductPriceService();
		service.odooApiClient = client;

		SimpleObject result = service.getPrices(null, "357", null, null, "3", null, null, "2", null);

		assertThat(client.path, is("/api/prices"));
		assertThat(client.params.get("product_ids"), is("357"));
		assertThat(client.params.get("provider_id"), is("3"));
		assertThat(client.params.get("quantity"), is("2"));

		SimpleObject pricelist = result.get("pricelist");
		assertThat(pricelist.get("id"), is((Object) 3));
		assertThat(pricelist.get("name"), is((Object) "Osu Community Pharmacy Pricelist"));
		List<SimpleObject> items = result.get("results");
		assertThat(items.get(0).get("price"), is((Object) 4.5));
		assertThat(items.get(0).get("quantity"), is((Object) 2.0));
		assertThat(items.get(0).get("code"), is(nullValue()));
	}

	@Test
	public void getPrices_shouldUseDefaultPaymentTypeOnlyWhenNoneGiven() {
		StubClient client = new StubClient();
		client.body = PRICES_JSON;
		ProductPriceService service = new ProductPriceService();
		service.odooApiClient = client;

		service.getPrices("Cpx", null, null, null, null, null, "  ", null, null);
		assertThat(client.params.get("payment_type"), is("cash"));

		service.getPrices("Cpx", null, null, null, null, null, "insurance", null, null);
		assertThat(client.params.get("payment_type"), is("insurance"));
	}

	@Test
	public void getPricelists_shouldMapIdAndName() {
		StubClient client = new StubClient();
		client.body = PRICELISTS_JSON;
		ProductPriceService service = new ProductPriceService();
		service.odooApiClient = client;

		SimpleObject result = service.getPricelists();

		assertThat(client.path, is("/api/data/pricelists"));
		List<SimpleObject> items = result.get("results");
		assertThat(items.size(), is(2));
		assertThat(items.get(1).get("id"), is((Object) 2));
		assertThat(items.get(1).get("name"), is((Object) "NHIA Pricelist"));
	}
}
