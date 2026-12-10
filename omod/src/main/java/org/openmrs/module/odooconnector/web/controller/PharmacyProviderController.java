/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 * <p>
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.odooconnector.web.controller;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.module.odooconnector.web.model.PharmacyProvider;
import org.openmrs.module.odooconnector.web.service.PharmacyProviderService;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Collections;
import java.util.List;

/**
 * REST endpoint: GET /openmrs/ws/rest/v1/odooconnector/pharmacyproviders
 *
 * Lists the pharmacies (Odoo providers) available for the Order Drug panel's pharmacy dropdown.
 * Returns results in the same {"results": [...]} shape as OpenMRS's own list resources, so the
 * frontend can consume it the same way it consumes e.g. /location?s=byTags. Never throws — on
 * any failure it returns an empty list.
 */
@Controller("odooconnector.PharmacyProviderController")
@RequestMapping(value = "/rest/" + RestConstants.VERSION_1 + "/odooconnector/pharmacyproviders")
public class PharmacyProviderController {

	private static final Log log = LogFactory.getLog(PharmacyProviderController.class);

	@Autowired
	PharmacyProviderService pharmacyProviderService;

	@RequestMapping(method = RequestMethod.GET)
	public @ResponseBody SimpleObject getProviders() {
		List<PharmacyProvider> providers;
		try {
			providers = pharmacyProviderService.getProviders();
		}
		catch (Exception e) {
			log.warn("[PharmacyProvider] Lookup failed — " + e.getMessage());
			providers = Collections.emptyList();
		}

		SimpleObject result = new SimpleObject();
		result.put("results", providers);
		return result;
	}
}
