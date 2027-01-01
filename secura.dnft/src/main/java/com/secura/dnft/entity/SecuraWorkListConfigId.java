package com.secura.dnft.entity;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

public class SecuraWorkListConfigId implements Serializable {
    private static final long serialVersionUID = 1L;

    private String apartmentId;
    private String worklistType;
    
    public SecuraWorkListConfigId() {
        super();
    }
	public SecuraWorkListConfigId(String apartmentId, String worklistType) {
		super();
		this.apartmentId = apartmentId;
		this.worklistType = worklistType;
	}
	public String getApartmentId() {
		return apartmentId;
	}
	public void setApartmentId(String apartmentId) {
		this.apartmentId = apartmentId;
	}
	public String getWorklistType() {
		return worklistType;
	}
	public void setWorklistType(String worklistType) {
		this.worklistType = worklistType;
	}
	public static long getSerialversionuid() {
		return serialVersionUID;
	}
    
    
    
}
