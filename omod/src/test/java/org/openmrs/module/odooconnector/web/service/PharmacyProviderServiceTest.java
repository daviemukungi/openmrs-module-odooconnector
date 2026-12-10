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
import org.openmrs.module.odooconnector.web.model.PharmacyProvider;

import java.util.List;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.junit.Assert.assertThat;

/**
 * Unit test for the response-parsing logic in PharmacyProviderService. It doesn't extend
 * BaseModuleContextSensitiveTest, thus it is run without the in-memory DB and Spring context.
 */
public class PharmacyProviderServiceTest {

	private final PharmacyProviderService service = new PharmacyProviderService();

	@Test
	public void parseResponse_shouldReturnProvidersOnSuccess() {
		String json = "{\"status\": \"success\", \"data\": ["
		        + "{\"id\": 1, \"name\": \"Ridge Hospital\", \"provider_type\": \"pharmacy\"}]}";

		List<PharmacyProvider> providers = service.parseResponse(json);

		assertThat(providers, hasSize(1));
		assertThat(providers.get(0).getId(), is(1));
		assertThat(providers.get(0).getName(), is("Ridge Hospital"));
		assertThat(providers.get(0).getProviderType(), is("pharmacy"));
	}

	@Test
	public void parseResponse_shouldReturnEmptyListWhenDataIsEmpty() {
		String json = "{\"status\": \"success\", \"data\": []}";

		List<PharmacyProvider> providers = service.parseResponse(json);

		assertThat(providers, is(empty()));
	}

	@Test
	public void parseResponse_shouldReturnEmptyListOnErrorStatus() {
		String json = "{\"status\": \"error\", \"error\": \"boom\"}";

		List<PharmacyProvider> providers = service.parseResponse(json);

		assertThat(providers, is(empty()));
	}

	@Test
	public void parseResponse_shouldReturnEmptyListForMalformedJson() {
		List<PharmacyProvider> providers = service.parseResponse("not-json");

		assertThat(providers, is(empty()));
	}
}
