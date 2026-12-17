package com.secura.dnft.security;

import java.util.List;

import com.secura.dnft.bean.ProfileAccountDetails;
import com.secura.dnft.request.response.CreateOtpResponse;

public class AuthTokenResponse {
	private String accessToken;
    private String refreshToken;
    private String tokenType;
    private long expiresIn;
    private String message;
    private String messageCode;
    private List<ProfileAccountDetails> accountDetails;
    private CreateOtpResponse createOtpResponse;
    
    public AuthTokenResponse(String accessToken, String refreshToken, String tokenType) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.tokenType = tokenType;
    }
    
	public AuthTokenResponse() {
		// TODO Auto-generated constructor stub
	}

	public String getAccessToken() {
		return accessToken;
	}
	public void setAccessToken(String accessToken) {
		this.accessToken = accessToken;
	}
	public String getRefreshToken() {
		return refreshToken;
	}
	public void setRefreshToken(String refreshToken) {
		this.refreshToken = refreshToken;
	}
	public String getTokenType() {
		return tokenType;
	}
	public void setTokenType(String tokenType) {
		this.tokenType = tokenType;
	}
	public long getExpiresIn() {
		return expiresIn;
	}
	public void setExpiresIn(long expiresIn) {
		this.expiresIn = expiresIn;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public String getMessageCode() {
		return messageCode;
	}

	public void setMessageCode(String messageCode) {
		this.messageCode = messageCode;
	}

	public List<ProfileAccountDetails> getAccountDetails() {
		return accountDetails;
	}

	public void setAccountDetails(List<ProfileAccountDetails> accountDetails) {
		this.accountDetails = accountDetails;
	}

	public CreateOtpResponse getCreateOtpResponse() {
		return createOtpResponse;
	}

	public void setCreateOtpResponse(CreateOtpResponse createOtpResponse) {
		this.createOtpResponse = createOtpResponse;
	}
    
    
}
