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

import org.junit.Before;
import org.junit.Test;
import org.openmrs.module.odooconnector.web.model.DrugStockInfo;
import org.openmrs.module.odooconnector.web.service.DrugStockService;
import org.openmrs.module.webservices.rest.SimpleObject;

import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

/**
 * This is a unit test, which verifies logic in DrugStockController. It doesn't extend
 * BaseModuleContextSensitiveTest, thus it is run without the in-memory DB and Spring context.
 *
 * DrugStockService is stubbed with a plain subclass rather than a Mockito mock: this module's
 * pinned Mockito/cglib version cannot proxy classes on newer JDKs (the same failure predates
 * this test, see OdooconnectorServiceTest), and a hand-written stub sidesteps that entirely.
 */
public class DrugStockControllerTest {

	private static final String DRUG_UUID = "5b33c979-2072-4596-9bd9-4bc186727250";

	private DrugStockController controller;

	private DrugStockInfo stubbedResult;

	private RuntimeException stubbedException;

	private String capturedProviderId;

	@Before
	public void setUp() {
		controller = new DrugStockController();
		controller.drugStockService = new DrugStockService() {

			@Override
			public DrugStockInfo getAvailableQuantity(String drugUuid, String providerId) {
				capturedProviderId = providerId;
				if (stubbedException != null) {
					throw stubbedException;
				}
				return stubbedResult;
			}
		};
	}

	@Test
	public void getStock_shouldReturnQuantityAndPriceWhenDrugIsAvailable() {
		DrugStockInfo info = new DrugStockInfo();
		info.setDrugUuid(DRUG_UUID);
		info.setDrugName("Ciprofloxacin 500 mg");
		info.setAvailable(true);
		info.setQuantityAvailable(245);
		info.setPrice(12.5);
		info.setPricelistName("Ridge Hospital Pricelist");
		stubbedResult = info;

		SimpleObject result = controller.getStock(DRUG_UUID, null);

		assertThat((Boolean) result.get("available"), is(true));
		assertThat((Double) result.get("quantityAvailable"), is(245.0));
		assertThat((String) result.get("drugName"), is("Ciprofloxacin 500 mg"));
		assertThat((Double) result.get("price"), is(12.5));
		assertThat((String) result.get("pricelistName"), is("Ridge Hospital Pricelist"));
		assertThat(result.containsKey("error"), is(false));
	}

	@Test
	public void getStock_shouldPassProviderIdThroughToService() {
		stubbedResult = DrugStockInfo.unavailable(DRUG_UUID, null);

		controller.getStock(DRUG_UUID, "1");

		assertThat(capturedProviderId, is("1"));
	}

	@Test
	public void getStock_shouldReturnErrorWhenServiceReportsUnavailable() {
		stubbedResult = DrugStockInfo.unavailable(DRUG_UUID, "Stock information unavailable");

		SimpleObject result = controller.getStock(DRUG_UUID, null);

		assertThat((Boolean) result.get("available"), is(false));
		assertThat((String) result.get("error"), is("Stock information unavailable"));
	}

	@Test
	public void getStock_shouldReturnErrorWhenServiceThrows() {
		stubbedException = new RuntimeException("boom");

		SimpleObject result = controller.getStock(DRUG_UUID, null);

		assertThat((Boolean) result.get("available"), is(false));
		assertThat((String) result.get("error"), is("Stock information unavailable"));
	}
}
