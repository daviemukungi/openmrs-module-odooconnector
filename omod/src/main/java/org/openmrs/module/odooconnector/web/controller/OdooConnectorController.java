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

import okhttp3.Authenticator;
import okhttp3.Call;
import okhttp3.Credentials;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.Route;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.openmrs.module.webservices.rest.SimpleObject;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;

/**
 * This class configured as controller using annotation and mapped with the URL of
 * 'module/${rootArtifactid}/${rootArtifactid}Link.form'.
 */
@Controller("${rootrootArtifactid}.OdooconnectorController")
@RequestMapping(value = "/rest/" + RestConstants.VERSION_1 + "/" + "odooconnector")
public class OdooConnectorController {
	
	/** Logger for this class and subclasses */
	protected final Log log = LogFactory.getLog(getClass());
	
	public static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");
	
	@RequestMapping(value = "/patient-balance", method = RequestMethod.GET)
	public @ResponseBody
	SimpleObject onGet(@RequestParam String identifier) throws IOException {
		String getUrl = "http://20.164.0.190:8069/api/wallet/info?patient=" + identifier;
		String authUrl = "http://20.164.0.190:8069/web/session/authenticate";
		SimpleObject simpleObject = new SimpleObject();
		
		String authDetailsJson = "{\n" + "    \"jsonrpc\": \"2.0\",\n" + "    \"method\": \"call\",\n"
		        + "    \"params\": {\n" + "        \"db\": \"odoo\",\n" + "        \"login\": \"admin\",\n"
		        + "        \"password\": \"admin\"\n" + "    },\n" + "    \"id\": 123\n" + "}";
		
		OkHttpClient client = createAuthenticatedClient(null);
		
		HttpUrl.Builder urlBuilder = HttpUrl.parse(authUrl).newBuilder();
		String url = urlBuilder.build().toString();
		
		RequestBody body = RequestBody.create(authDetailsJson, JSON);
		
		Request request = new Request.Builder().url(url).post(body).build();
		
		Call call = client.newCall(request);
		Response response = call.execute();
		if (response.isSuccessful()) {
			simpleObject = SimpleObject.parseJson(response.body().string());
			HashMap resultObject = simpleObject.get("result");
			String sessionId = (String) resultObject.get("session_id");
			
			// Initiate second request
			String getBalanceUrl = HttpUrl.parse(getUrl).newBuilder().build().toString();
			client = createAuthenticatedClient(sessionId);
			
			request = new Request.Builder().url(getBalanceUrl).addHeader("Cookie", "session_id=" + sessionId).build();
			
			call = client.newCall(request);
			response = call.execute();
			
			simpleObject = SimpleObject.parseJson(response.body().string());
		}
		
		return simpleObject;
	}
	
	private OkHttpClient createAuthenticatedClient(final String sessionId) {
		return new OkHttpClient.Builder().authenticator(new Authenticator() {
			
			public Request authenticate(Route route, Response response) throws IOException {
				if (StringUtils.isNotEmpty(sessionId)) {
					return response.request().newBuilder().header("session_id", sessionId).build();
				} else {
					return response.request().newBuilder().build();
				}
			}
		}).build();
	}
	
}
