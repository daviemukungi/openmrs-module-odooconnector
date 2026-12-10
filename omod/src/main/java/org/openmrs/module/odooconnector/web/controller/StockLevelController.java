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
import org.openmrs.module.odooconnector.web.service.StockLevelService;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.servlet.http.HttpServletResponse;

/**
 * REST endpoint: GET /openmrs/ws/rest/v1/odooconnector/stocklevels
 *
 * Proxies Odoo's /api/stock/levels. Parameters:
 * <ul>
 * <li>productCodes or productIds (one required) — comma-separated Odoo default codes / ids</li>
 * <li>warehouseId, warehouseName, providerId, providerName (optional) — scope the quantities</li>
 * </ul>
 * Success: {"results": [{productId, name, code, qtyAvailable, virtualAvailable, available}],
 * "warehouse": {id, name}}. Products Odoo does not know are left out of results.
 * Failure: {"error": "..."} with 400 (bad input), Odoo's status, or 502 (Odoo unreachable).
 */
@Controller("odooconnector.StockLevelController")
@RequestMapping(value = "/rest/" + RestConstants.VERSION_1 + "/odooconnector/stocklevels")
public class StockLevelController {

	private static final Log log = LogFactory.getLog(StockLevelController.class);

	@Autowired
	StockLevelService stockLevelService;

	@RequestMapping(method = RequestMethod.GET)
	public @ResponseBody SimpleObject getStockLevels(
	        @RequestParam(value = "productCodes", required = false) String productCodes,
	        @RequestParam(value = "productIds", required = false) String productIds,
	        @RequestParam(value = "warehouseId", required = false) String warehouseId,
	        @RequestParam(value = "warehouseName", required = false) String warehouseName,
	        @RequestParam(value = "providerId", required = false) String providerId,
	        @RequestParam(value = "providerName", required = false) String providerName,
	        HttpServletResponse response) {
		if (OdooProxyResponses.isBlank(productCodes) && OdooProxyResponses.isBlank(productIds)) {
			return OdooProxyResponses.badRequest(response, "Either 'productCodes' or 'productIds' is required");
		}
		try {
			return OdooProxyResponses.finish(response, stockLevelService.getStockLevels(productCodes, productIds,
			    warehouseId, warehouseName, providerId, providerName));
		}
		catch (Exception e) {
			log.warn("[StockLevels] Lookup failed — " + e.getMessage(), e);
			return OdooProxyResponses.unavailable(response);
		}
	}
}
