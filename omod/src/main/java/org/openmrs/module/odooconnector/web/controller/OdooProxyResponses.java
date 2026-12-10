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

import org.openmrs.module.webservices.rest.SimpleObject;

import javax.servlet.http.HttpServletResponse;

/**
 * Shared response handling for the controllers that proxy Moment Odoo endpoints.
 */
final class OdooProxyResponses {
	
	static final String UNAVAILABLE_MESSAGE = "Odoo is unreachable";
	
	private OdooProxyResponses() {
	}
	
	static boolean isBlank(String s) {
		return s == null || s.trim().isEmpty();
	}
	
	static SimpleObject badRequest(HttpServletResponse response, String message) {
		if (response != null) {
			response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
		}
		SimpleObject result = new SimpleObject();
		result.put("error", message);
		return result;
	}
	
	/** A service result carrying "error" gets Odoo's HTTP status applied and "httpStatus" removed. */
	static SimpleObject finish(HttpServletResponse response, SimpleObject result) {
		if (result.containsKey("error")) {
			Object status = result.remove("httpStatus");
			if (response != null) {
				response.setStatus(status instanceof Integer ? (Integer) status : HttpServletResponse.SC_BAD_GATEWAY);
			}
		}
		return result;
	}
	
	static SimpleObject unavailable(HttpServletResponse response) {
		if (response != null) {
			response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
		}
		SimpleObject result = new SimpleObject();
		result.put("error", UNAVAILABLE_MESSAGE);
		return result;
	}
}
