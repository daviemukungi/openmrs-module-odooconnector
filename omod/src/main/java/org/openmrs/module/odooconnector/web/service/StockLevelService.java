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
 * Stock levels for one or more products, from Odoo's GET /api/stock/levels ("Stock Levels" in
 * resources/moment-bahmni-addons.postman_collection.json).
 *
 * Products are selected by default code ({@code productCodes}) or Odoo product id
 * ({@code productIds}), comma-separated. Stock can be scoped to a warehouse by
 * warehouseId/warehouseName, or to a pharmacy's linked warehouse by providerId/providerName;
 * without either, quantities are company-wide.
 */
@Service
public class StockLevelService {

	static final String PATH = "/api/stock/levels";

	@Autowired
	OdooApiClient odooApiClient;

	/**
	 * @return {"results": [{productId, name, code, qtyAvailable, virtualAvailable, available}],
	 *         "warehouse": {id, name}} — warehouse only when Odoo resolved one — or {"error": ...}
	 *         with {@link OdooApiClient.Result#getHttpStatus()} in "httpStatus".
	 */
	public SimpleObject getStockLevels(String productCodes, String productIds, String warehouseId,
	        String warehouseName, String providerId, String providerName) {
		Map<String, String> params = new LinkedHashMap<String, String>();
		params.put("product_codes", productCodes);
		params.put("product_ids", productIds);
		params.put("warehouse_id", warehouseId);
		params.put("warehouse_name", warehouseName);
		params.put("provider_id", providerId);
		params.put("provider_name", providerName);
		return toResponse(odooApiClient.get(PATH, params));
	}

	static SimpleObject toResponse(OdooApiClient.Result result) {
		if (!result.isSuccess()) {
			return OdooResponses.error(result);
		}
		JsonNode root = result.getRoot();
		List<SimpleObject> items = new ArrayList<SimpleObject>();
		Iterator<Map.Entry<String, JsonNode>> it = root.path("data").fields();
		while (it.hasNext()) {
			JsonNode p = it.next().getValue();
			double qty = p.path("qty_available").asDouble(0);
			SimpleObject item = OdooResponses.product(p);
			item.put("qtyAvailable", qty);
			item.put("virtualAvailable", p.path("virtual_available").asDouble(0));
			item.put("available", qty > 0);
			items.add(item);
		}
		SimpleObject response = new SimpleObject();
		response.put("results", items);
		if (root.path("warehouse").isObject()) {
			response.put("warehouse", OdooResponses.idName(root.path("warehouse")));
		}
		return response;
	}
}
