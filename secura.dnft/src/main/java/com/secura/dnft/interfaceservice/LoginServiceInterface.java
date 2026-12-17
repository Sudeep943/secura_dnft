package com.secura.dnft.interfaceservice;

import com.secura.dnft.entity.ProfileAccount;
import com.secura.dnft.request.response.LoginRequest;
import com.secura.dnft.security.AuthTokenResponse;
import com.secura.dnft.security.BusinessException;

public interface LoginServiceInterface {
	
	public AuthTokenResponse authenticateUser(String profileId, String password,String device, String locationIp,String apartmentId,String role,String position,String flatId,boolean isWeb, boolean newUser,boolean loginOtpValidated) throws BusinessException;
	
	public void getAllProfiles(String profileId)throws BusinessException;
	
	public void pushLoginDetailsToLoginDB(String profileId, String refreshToken, String device, String locationIp,boolean failedLogin)throws BusinessException;
	
	public void createMultipleLoginProfileResponse(ProfileAccount prflAccount) throws BusinessException;
	
	public void loginUser(LoginRequest loginRequest) throws BusinessException;
	
	AuthTokenResponse refreshAccessToken(
			 String incomingRefreshToken,
		        String device,
		        String locationIp,boolean isWeb 
	) throws BusinessException;

	public AuthTokenResponse signOut(String incomingRefreshToken, String device) throws BusinessException;

	AuthTokenResponse createAccestokenForLoginOtpValidation(String profileId, boolean loginOtpValidated, String device,
			String locationIp) throws BusinessException;

	boolean validateLoginOtpToken(String token, String sanitizedProfileId, String device, String locationIp)
			throws BusinessException;

}
