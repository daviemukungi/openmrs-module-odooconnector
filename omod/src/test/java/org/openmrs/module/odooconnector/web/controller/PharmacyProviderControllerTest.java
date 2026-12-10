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
import org.openmrs.module.odooconnector.web.model.PharmacyProvider;
import org.openmrs.module.odooconnector.web.service.PharmacyProviderService;
import org.openmrs.module.webservices.rest.SimpleObject;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

/**
 * This is a unit test, which verifies logic in PharmacyProviderController. It doesn't extend
 * BaseModuleContextSensitiveTest, thus it is run without the in-memory DB and Spring context.
 *
 * PharmacyProviderService is stubbed with a plain subclass rather than a Mockito mock — this
 * module's pinned Mockito/cglib version cannot proxy classes on newer JDKs (see
 * DrugStockControllerTest for the same workaround).
 */
public class PharmacyProviderControllerTest {

	private PharmacyProviderController controller;

	private List<PharmacyProvider> stubbedResult = Collections.emptyList();

	private RuntimeException stubbedException;

	@Before
	public void setUp() {
		controller = new PharmacyProviderController();
		controller.pharmacyProviderService = new PharmacyProviderService() {

			@Override
			public List<PharmacyProvider> getProviders() {
				if (stubbedException != null) {
					throw stubbedException;
				}
				return stubbedResult;
			}
		};
	}

	@Test
	public void getProviders_shouldReturnResultsFromService() {
		stubbedResult = Arrays.asList(new PharmacyProvider(1, "Ridge Hospital", "pharmacy"));

		SimpleObject result = controller.getProviders();

		@SuppressWarnings("unchecked")
		List<PharmacyProvider> results = (List<PharmacyProvider>) result.get("results");
		assertThat(results, hasSize(1));
		assertThat(results.get(0).getName(), is("Ridge Hospital"));
	}

	@Test
	public void getProviders_shouldReturnEmptyResultsWhenServiceThrows() {
		stubbedException = new RuntimeException("boom");

		SimpleObject result = controller.getProviders();

		@SuppressWarnings("unchecked")
		List<PharmacyProvider> results = (List<PharmacyProvider>) result.get("results");
		assertThat(results, hasSize(0));
	}
}
