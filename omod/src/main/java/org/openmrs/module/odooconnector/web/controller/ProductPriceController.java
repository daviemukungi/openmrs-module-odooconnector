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
import org.openmrs.module.odooconnector.web.service.ProductPriceService;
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
 * REST endpoints proxying Odoo pricing:
 * <ul>
 * <li>GET /openmrs/ws/rest/v1/odooconnector/prices — Odoo /api/prices. Parameters:
 * productCodes or productIds (one required, comma-separated); optional pricelistId,
 * pricelistName, providerId, providerName, paymentType (insurance | cash | copay), quantity,
 * partnerId. Success: {"pricelist": {id, name}, "results": [{productId, name, code, price,
 * quantity}]}.</li>
 * <li>GET /openmrs/ws/rest/v1/odooconnector/pricelists — Odoo /api/data/pricelists.
 * Success: {"results": [{id, name}]}.</li>
 * </ul>
 * Failure: {"error": "..."} with 400 (bad input), Odoo's status, or 502 (Odoo unreachable).
 */
@Controller("odooconnector.ProductPriceController")
@RequestMapping(value = "/rest/" + RestConstants.VERSION_1 + "/odooconnector")
public class ProductPriceController {

	private static final Log log = LogFactory.getLog(ProductPriceController.class);

	@Autowired
	ProductPriceService productPriceService;

	@RequestMapping(value = "/prices", method = RequestMethod.GET)
	public @ResponseBody SimpleObject getPrices(
	        @RequestParam(value = "productCodes", required = false) String productCodes,
	        @RequestParam(value = "productIds", required = false) String productIds,
	        @RequestParam(value = "pricelistId", required = false) String pricelistId,
	        @RequestParam(value = "pricelistName", required = false) String pricelistName,
	        @RequestParam(value = "providerId", required = false) String providerId,
	        @RequestParam(value = "providerName", required = false) String providerName,
	        @RequestParam(value = "paymentType", required = false) String paymentType,
	        @RequestParam(value = "quantity", required = false) String quantity,
	        @RequestParam(value = "partnerId", required = false) String partnerId, HttpServletResponse response) {
		if (OdooProxyResponses.isBlank(productCodes) && OdooProxyResponses.isBlank(productIds)) {
			return OdooProxyResponses.badRequest(response, "Either 'productCodes' or 'productIds' is required");
		}
		try {
			return OdooProxyResponses.finish(response, productPriceService.getPrices(productCodes, productIds,
			    pricelistId, pricelistName, providerId, providerName, paymentType, quantity, partnerId));
		}
		catch (Exception e) {
			log.warn("[Prices] Lookup failed — " + e.getMessage(), e);
			return OdooProxyResponses.unavailable(response);
		}
	}

	@RequestMapping(value = "/pricelists", method = RequestMethod.GET)
	public @ResponseBody SimpleObject getPricelists(HttpServletResponse response) {
		try {
			return OdooProxyResponses.finish(response, productPriceService.getPricelists());
		}
		catch (Exception e) {
			log.warn("[Pricelists] Lookup failed — " + e.getMessage(), e);
			return OdooProxyResponses.unavailable(response);
		}
	}
}
