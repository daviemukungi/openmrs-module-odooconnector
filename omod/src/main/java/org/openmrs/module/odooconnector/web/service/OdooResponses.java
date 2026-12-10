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

/**
 * Helpers that turn Odoo's snake_case JSON into the camelCase {@link SimpleObject}s returned by the
 * odooconnector REST endpoints.
 */
final class OdooResponses {
	
	private OdooResponses() {
	}
	
	static SimpleObject error(OdooApiClient.Result result) {
		SimpleObject response = new SimpleObject();
		response.put("error", result.getError());
		response.put("httpStatus", result.getHttpStatus());
		return response;
	}
	
	static SimpleObject idName(JsonNode node) {
		SimpleObject o = new SimpleObject();
		o.put("id", node.path("id").isNumber() ? node.path("id").asInt() : null);
		o.put("name", node.path("name").asText(null));
		return o;
	}
	
	/** productId / name / code; Odoo sends code=false for products without a default code. */
	static SimpleObject product(JsonNode p) {
		SimpleObject o = new SimpleObject();
		o.put("productId", p.path("product_id").isNumber() ? p.path("product_id").asInt() : null);
		o.put("name", p.path("name").asText(null));
		o.put("code", p.path("code").isTextual() ? p.path("code").asText() : null);
		return o;
	}
}
