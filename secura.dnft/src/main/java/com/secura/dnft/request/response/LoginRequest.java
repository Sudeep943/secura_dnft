package com.secura.dnft.request.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;

public class LoginRequest {

	@NotBlank(message = "User ID / Profile ID is required")
	private String username;
	
	@NotBlank(message = "Password is required")
    private String password;
    private String otp;
    private String sessionId;
    private String otpId;
   // private ProfileAccountDetails accountDetails;
    private String flatID;
    private String apartmentId;
    
    @JsonProperty("isWeb")
    private boolean isWeb;
    private String role;
    private String position;
    private String loginOtp;
    
    
    
	public String getSessionId() {
		return sessionId;
	}
	public void setSessionId(String sessionId) {
		this.sessionId = sessionId;
	}
	public String getOtpId() {
		return otpId;
	}
	public void setOtpId(String otpId) {
		this.otpId = otpId;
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
	public String getUsername() {
		return username;
	}
	public void setUsername(String username) {
		this.username = username;
	}
	public String getPassword() {
		return password;
	}
	public void setPassword(String password) {
		this.password = password;
	}
	public String getOtp() {
		return otp;
	}
	public void setOtp(String otp) {
		this.otp = otp;
	}
	public String getFlatID() {
		return flatID;
	}
	public void setFlatID(String flatID) {
		this.flatID = flatID;
	}
	public String getApartmentId() {
		return apartmentId;
	}
	public void setApartmentId(String apartmentId) {
		this.apartmentId = apartmentId;
	}
	public boolean isWeb() {
		return isWeb;
	}
	
	
	public String getLoginOtp() {
		return loginOtp;
	}
	public void setLoginOtp(String loginOtp) {
		this.loginOtp = loginOtp;
	}
	@JsonProperty("isWeb")
	public void setWeb(boolean isWeb) {
		this.isWeb = isWeb;
	}
    
	
}
