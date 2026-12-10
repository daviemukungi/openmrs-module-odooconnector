/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.odooconnector.web.controller;

import org.junit.Test;
import org.openmrs.module.odooconnector.web.service.ProductPriceService;
import org.openmrs.module.odooconnector.web.service.StockLevelService;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertThat;

/**
 * Input validation and HTTP status handling of StockLevelController and ProductPriceController.
 * Services are stubbed with plain subclasses (see DrugStockControllerTest for why not Mockito).
 */
public class StockLevelAndPriceControllerTest {

	private static SimpleObject odooError(String message, int status) {
		SimpleObject o = new SimpleObject();
		o.put("error", message);
		o.put("httpStatus", status);
		return o;
	}

	private StockLevelController stockController(final SimpleObject answer, final RuntimeException failure) {
		StockLevelController controller = new StockLevelController();
		controller.stockLevelService = new StockLevelService() {

			@Override
			public SimpleObject getStockLevels(String productCodes, String productIds, String warehouseId,
			        String warehouseName, String providerId, String providerName) {
				if (failure != null) {
					throw failure;
				}
				return answer;
			}
		};
		return controller;
	}

	private ProductPriceController priceController(final SimpleObject answer) {
		ProductPriceController controller = new ProductPriceController();
		controller.productPriceService = new ProductPriceService() {

			@Override
			public SimpleObject getPrices(String productCodes, String productIds, String pricelistId,
			        String pricelistName, String providerId, String providerName, String paymentType,
			        String quantity, String partnerId) {
				return answer;
			}

			@Override
			public SimpleObject getPricelists() {
				return answer;
			}
		};
		return controller;
	}

	@Test
	public void stockLevels_shouldReturn400WithoutProductFilter() {
		MockHttpServletResponse response = new MockHttpServletResponse();

		SimpleObject result = stockController(new SimpleObject(), null).getStockLevels(" ", null, null, null, null,
		    null, response);

		assertThat(response.getStatus(), is(400));
		assertThat(result.get("error"), is((Object) "Either 'productCodes' or 'productIds' is required"));
	}

	@Test
	public void stockLevels_shouldReturnServiceResultWith200() {
		MockHttpServletResponse response = new MockHttpServletResponse();
		SimpleObject answer = new SimpleObject();
		answer.put("results", new java.util.ArrayList<Object>());

		SimpleObject result = stockController(answer, null).getStockLevels("Cpx", null, null, null, null, null,
		    response);

		assertThat(response.getStatus(), is(200));
		assertThat(result, hasKey("results"));
	}

	@Test
	public void stockLevels_shouldApplyOdooStatusAndHideIt() {
		MockHttpServletResponse response = new MockHttpServletResponse();

		SimpleObject result = stockController(odooError("Odoo is unreachable", 502), null).getStockLevels("Cpx", null,
		    null, null, null, null, response);

		assertThat(response.getStatus(), is(502));
		assertThat(result.get("error"), is((Object) "Odoo is unreachable"));
		assertThat(result, not(hasKey("httpStatus")));
	}

	@Test
	public void stockLevels_shouldReturn502WhenServiceThrows() {
		MockHttpServletResponse response = new MockHttpServletResponse();

		SimpleObject result = stockController(null, new IllegalStateException("boom")).getStockLevels("Cpx", null,
		    null, null, null, null, response);

		assertThat(response.getStatus(), is(502));
		assertThat(result.get("error"), is((Object) "Odoo is unreachable"));
	}

	@Test
	public void prices_shouldReturn400WithoutProductFilter() {
		MockHttpServletResponse response = new MockHttpServletResponse();

		priceController(new SimpleObject()).getPrices(null, "", null, null, null, null, "cash", null, null, response);

		assertThat(response.getStatus(), is(400));
	}

	@Test
	public void prices_shouldApplyOdoo404() {
		MockHttpServletResponse response = new MockHttpServletResponse();

		SimpleObject result = priceController(odooError("No pricelist found", 404)).getPrices("Cpx", null, null, null,
		    null, null, null, null, null, response);

		assertThat(response.getStatus(), is(404));
		assertThat(result.get("error"), is((Object) "No pricelist found"));
	}

	@Test
	public void pricelists_shouldReturnServiceResult() {
		MockHttpServletResponse response = new MockHttpServletResponse();
		SimpleObject answer = new SimpleObject();
		answer.put("results", new java.util.ArrayList<Object>());

		SimpleObject result = priceController(answer).getPricelists(response);

		assertThat(response.getStatus(), is(200));
		assertThat(result, hasKey("results"));
	}
}
