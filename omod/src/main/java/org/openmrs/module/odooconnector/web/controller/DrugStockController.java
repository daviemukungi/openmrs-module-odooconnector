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
import org.openmrs.module.odooconnector.web.model.DrugStockInfo;
import org.openmrs.module.odooconnector.web.service.DrugStockService;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * REST endpoint: GET /openmrs/ws/rest/v1/odooconnector/drugstock?drugUuid=&lt;uuid&gt;&amp;providerId=&lt;id&gt;
 *
 * Returns the available stock quantity and price for a drug, sourced from the external stock
 * API. The optional providerId parameter (the pharmacy selected on the Order Drug panel, from
 * {@code /odooconnector/pharmacyproviders}) scopes both the quantity and the price/pricelist to
 * that pharmacy. This is purely informational — it never throws, and it must never be used to
 * block or gate prescribing/dispensing on the frontend.
 */
@Controller("odooconnector.DrugStockController")
@RequestMapping(value = "/rest/" + RestConstants.VERSION_1 + "/odooconnector/drugstock")
public class DrugStockController {

	private static final Log log = LogFactory.getLog(DrugStockController.class);

	@Autowired
	DrugStockService drugStockService;

	@RequestMapping(method = RequestMethod.GET)
	public @ResponseBody SimpleObject getStock(@RequestParam("drugUuid") String drugUuid,
	        @RequestParam(value = "providerId", required = false) String providerId) {
		DrugStockInfo info;
		try {
			info = drugStockService.getAvailableQuantity(drugUuid, providerId);
		}
		catch (Exception e) {
			log.warn("[DrugStock] Lookup failed for drugUuid=" + drugUuid + " — " + e.getMessage());
			info = DrugStockInfo.unavailable(drugUuid, "Stock information unavailable");
		}

		SimpleObject result = new SimpleObject();
		result.put("drugUuid", drugUuid);
		result.put("available", info.isAvailable());
		result.put("quantityAvailable", info.getQuantityAvailable());
		if (info.getError() != null) {
			result.put("error", info.getError());
		}
		else {
			result.put("drugName", info.getDrugName());
			result.put("price", info.getPrice());
			result.put("pricelistName", info.getPricelistName());
		}
		return result;
	}
}
