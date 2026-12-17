package com.secura.dnft.security;



public class JwtUserClaims {
	private String profileId;
    private String userId;
    private String apartmentId;
    private String role;
    private String position;
    private String flatId;
    
    public JwtUserClaims(
            String profileId,
            String userId,
            String apartmentId,
            String role,
            String position,
            String flatId
    ) {
        this.profileId = profileId;
        this.userId = userId;
        this.apartmentId = apartmentId;
        this.role = role;
        this.position = position;
        this.flatId = flatId;
    }
    
	public String getProfileId() {
		return profileId;
	}
	public void setProfileId(String profileId) {
		this.profileId = profileId;
	}
	public String getUserId() {
		return userId;
	}
	public void setUserId(String userId) {
		this.userId = userId;
	}
	public String getApartmentId() {
		return apartmentId;
	}
	public void setApartmentId(String apartmentId) {
		this.apartmentId = apartmentId;
	}
	public String getRole() {
		return role;
	}
	public void setRole(String role) {
		this.role = role;
	}
	public String getPosition() {
		return position;
	}
	public void setPosition(String position) {
		this.position = position;
	}
	public String getFlatId() {
		return flatId;
	}
	public void setFlatId(String flatId) {
		this.flatId = flatId;
	}
    
    
}
