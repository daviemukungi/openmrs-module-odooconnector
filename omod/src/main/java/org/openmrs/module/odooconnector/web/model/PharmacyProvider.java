/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 * <p>
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.odooconnector.web.model;

/**
 * A pharmacy/facility (Odoo {@code moment.provider} record) that drug stock can be charged against.
 * Selecting one on the Order Drug panel scopes both the stock quantity shown and the
 * pricelist/price used, via {@code provider_id} on the available-quantity endpoint.
 */
public class PharmacyProvider {
	
	private Integer id;
	
	private String name;
	
	private String providerType;
	
	public PharmacyProvider() {
	}
	
	public PharmacyProvider(Integer id, String name, String providerType) {
		this.id = id;
		this.name = name;
		this.providerType = providerType;
	}
	
	public Integer getId() {
		return id;
	}
	
	public void setId(Integer id) {
		this.id = id;
	}
	
	public String getName() {
		return name;
	}
	
	public void setName(String name) {
		this.name = name;
	}
	
	public String getProviderType() {
		return providerType;
	}
	
	public void setProviderType(String providerType) {
		this.providerType = providerType;
	}
}
