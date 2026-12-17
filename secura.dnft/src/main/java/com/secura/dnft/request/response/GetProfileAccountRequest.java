package com.secura.dnft.request.response;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class GetProfileAccountRequest {
    @NotBlank
    private String profileId;

    @NotBlank
    private String apartmentId;

	public String getProfileId() {
		return profileId;
	}

	public void setProfileId(String profileId) {
		this.profileId = profileId;
	}

	public String getApartmentId() {
		return apartmentId;
	}

	public void setApartmentId(String apartmentId) {
		this.apartmentId = apartmentId;
	}
    
    
    
}
