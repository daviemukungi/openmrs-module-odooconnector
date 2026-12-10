/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 * <p>
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.odooconnector.web.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Product prices and the list of pricelists, from Odoo's GET /api/prices and
 * GET /api/data/pricelists ("Prices" and "api/data &gt; Pricelists" in
 * resources/moment-bahmni-addons.postman_collection.json).
 *
 * Odoo picks the pricelist in this order: pricelistId/pricelistName, then the
 * providerId/providerName's linked pricelist, then paymentType (insurance → NHIA Pricelist,
 * cash/copay → Public Pricelist), then Public Pricelist. When the caller sends no paymentType,
 * odooconnector.stock.paymentType is used, matching {@link DrugStockService}.
 */
@Service
public class ProductPriceService {

	static final String PRICES_PATH = "/api/prices";

	static final String PRICELISTS_PATH = "/api/data/pricelists";

	@Autowired
	OdooApiClient odooApiClient;

	/**
	 * @return {"pricelist": {id, name}, "results": [{productId, name, code, price, quantity}]}
	 *         or {"error": ...}.
	 */
	public SimpleObject getPrices(String productCodes, String productIds, String pricelistId,
	        String pricelistName, String providerId, String providerName, String paymentType, String quantity,
	        String partnerId) {
		Map<String, String> params = new LinkedHashMap<String, String>();
		params.put("product_codes", productCodes);
		params.put("product_ids", productIds);
		params.put("pricelist_id", pricelistId);
		params.put("pricelist_name", pricelistName);
		params.put("provider_id", providerId);
		params.put("provider_name", providerName);
		params.put("payment_type", isBlank(paymentType) ? odooApiClient.getDefaultPaymentType() : paymentType);
		params.put("quantity", quantity);
		params.put("partner_id", partnerId);
		return toPricesResponse(odooApiClient.get(PRICES_PATH, params));
	}

	/**
	 * @return {"results": [{id, name}]} or {"error": ...}.
	 */
	public SimpleObject getPricelists() {
		return toPricelistsResponse(odooApiClient.get(PRICELISTS_PATH, null));
	}

	static SimpleObject toPricesResponse(OdooApiClient.Result result) {
		if (!result.isSuccess()) {
			return OdooResponses.error(result);
		}
		JsonNode root = result.getRoot();
		List<SimpleObject> items = new ArrayList<SimpleObject>();
		Iterator<Map.Entry<String, JsonNode>> it = root.path("data").fields();
		while (it.hasNext()) {
			JsonNode p = it.next().getValue();
			SimpleObject item = OdooResponses.product(p);
			item.put("price", p.path("price").isNumber() ? p.path("price").asDouble() : null);
			item.put("quantity", p.path("quantity").asDouble(1.0));
			items.add(item);
		}
		SimpleObject response = new SimpleObject();
		if (root.path("pricelist").isObject()) {
			response.put("pricelist", OdooResponses.idName(root.path("pricelist")));
		}
		response.put("results", items);
		return response;
	}

	static SimpleObject toPricelistsResponse(OdooApiClient.Result result) {
		if (!result.isSuccess()) {
			return OdooResponses.error(result);
		}
		List<SimpleObject> items = new ArrayList<SimpleObject>();
		for (JsonNode p : result.getRoot().path("data")) {
			items.add(OdooResponses.idName(p));
		}
		SimpleObject response = new SimpleObject();
		response.put("results", items);
		return response;
	}

	private static boolean isBlank(String s) {
		return s == null || s.trim().isEmpty();
	}
}
