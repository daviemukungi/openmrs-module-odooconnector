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
 * Result of a drug stock availability lookup. This is a display-only DTO — a missing mapping, a
 * downstream error, or an unreachable API all resolve to {@link #unavailable} rather than throwing,
 * so callers (e.g. {@code DrugStockController}) never need to block prescribing/dispensing on this
 * information.
 */
public class DrugStockInfo {
	
	private String drugUuid;
	
	private String drugName;
	
	private boolean available;
	
	private double quantityAvailable;
	
	private Double price;
	
	private String pricelistName;
	
	private String error;
	
	public DrugStockInfo() {
	}
	
	/**
	 * Builds a result carrying no usable stock figure, annotated with why (e.g. "no product
	 * mapping", "API timeout", "malformed response"). {@link #getError()} being non-null is what
	 * tells the frontend to render "Stock information unavailable" instead of a quantity.
	 */
	public static DrugStockInfo unavailable(String drugUuid, String error) {
		DrugStockInfo info = new DrugStockInfo();
		info.setDrugUuid(drugUuid);
		info.setAvailable(false);
		info.setQuantityAvailable(0);
		info.setError(error);
		return info;
	}
	
	public String getDrugUuid() {
		return drugUuid;
	}
	
	public void setDrugUuid(String drugUuid) {
		this.drugUuid = drugUuid;
	}
	
	public String getDrugName() {
		return drugName;
	}
	
	public void setDrugName(String drugName) {
		this.drugName = drugName;
	}
	
	public boolean isAvailable() {
		return available;
	}
	
	public void setAvailable(boolean available) {
		this.available = available;
	}
	
	public double getQuantityAvailable() {
		return quantityAvailable;
	}
	
	public void setQuantityAvailable(double quantityAvailable) {
		this.quantityAvailable = quantityAvailable;
	}
	
	public String getError() {
		return error;
	}
	
	public void setError(String error) {
		this.error = error;
	}
	
	public Double getPrice() {
		return price;
	}
	
	public void setPrice(Double price) {
		this.price = price;
	}
	
	public String getPricelistName() {
		return pricelistName;
	}
	
	public void setPricelistName(String pricelistName) {
		this.pricelistName = pricelistName;
	}
}
