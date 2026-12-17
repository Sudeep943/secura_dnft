package com.secura.dnft.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.core.type.TypeReference;
import com.secura.dnft.bean.ProfileAccountDetails;
import com.secura.dnft.dao.ProfileRepository;
import com.secura.dnft.entity.Profile;
import com.secura.dnft.generic.bean.ErrorMessage;
import com.secura.dnft.generic.bean.ErrorMessageCode;
import com.secura.dnft.generic.bean.SuccessMessage;
import com.secura.dnft.generic.bean.SuccessMessageCode;
import com.secura.dnft.request.response.CreateOtpResponse;
import com.secura.dnft.request.response.LoginRequest;
import com.secura.dnft.request.response.LoginResponse;
import com.secura.dnft.request.response.RefreshTokenRequest;
import com.secura.dnft.request.response.SignOutRequest;
import com.secura.dnft.request.response.UpdatePasswordRequest;
import com.secura.dnft.request.response.UpdatePasswordResponse;
import com.secura.dnft.security.AuthCryptoUtil;
import com.secura.dnft.security.AuthTokenResponse;
import com.secura.dnft.security.BusinessException;
import com.secura.dnft.security.JwtUtil;
import com.secura.dnft.security.LoginException;
import com.secura.dnft.service.GenericService;
import com.secura.dnft.service.LoginService;
import com.secura.dnft.service.LoginServiceImpl;
import com.secura.dnft.service.LoginUtilServices;
import com.secura.dnft.service.ProfileServices;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/auth")
public class LoginController {

	@Autowired
	JwtUtil jwtUtil;

	@Autowired
	LoginService loginService;
	
	@Autowired
	ProfileServices profileServices;
	
	@Autowired
	GenericService genericService;
	
	@Autowired
	LoginServiceImpl loginServiceImpl;
	
	@Autowired
	AuthCryptoUtil authCryptoUtil;
	
	@Autowired
	ProfileRepository profileRepository;
	
	@Autowired
	LoginUtilServices loginUtilServices;
	
	@PostMapping("/login")
	@CrossOrigin(origins = "*")
	public LoginResponse login(@RequestBody LoginRequest request) {
		LoginResponse loginResponse = new LoginResponse();
		try {
			loginResponse = loginService.login(request);
		} catch (LoginException le) {
			loginResponse.setAccountDetails(le.getAccountDetails());
			loginResponse.setMessage(le.getErrorMessage());
			loginResponse.setMessageCode(le.getErrorMessageCode());
		} catch (Exception e) {
			loginResponse.setMessage(ErrorMessage.ERR_MESSAGE_33);
			loginResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
		}

		return loginResponse;
	}
	
	
	
	@PostMapping("/updatePassword")
	@CrossOrigin(origins = "*")
	public UpdatePasswordResponse login(@RequestBody UpdatePasswordRequest request) {
		UpdatePasswordResponse updatePasswordResponse = null;
		try {
			updatePasswordResponse = loginService.updatePassword(request);
		} catch (LoginException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return updatePasswordResponse;
	}

	@PostMapping("/validateToken")
	@CrossOrigin(origins = "*")
	public boolean validateToken(@RequestBody String token) {
		return jwtUtil.validateToken(token);

	}
	
	
	
	@PostMapping("/loginUser")
	public ResponseEntity<AuthTokenResponse> login(
	        @RequestBody LoginRequest request,
	        HttpServletRequest httpRequest,
	        HttpServletResponse httpResponse
	)
	{
		AuthTokenResponse authResponse = new AuthTokenResponse();
		List<ProfileAccountDetails> accountDetails= new ArrayList<>();
		String device=loginUtilServices.extractDevice(httpRequest);
		String location=httpRequest.getRemoteAddr();
		try {
		if(request.getUsername()==null || request.getPassword()==null) {
			throw new BusinessException(ErrorMessage.ERR_MESSAGE_67,ErrorMessageCode.ERR_MESSAGE_67);

		}
		Optional<Profile> profile = java.util.Optional.empty();
		profile=Optional.of(profileServices.getProfileEntity(request.getUsername()));
		
		if(profile.isPresent()) {
			if(loginUtilServices.validateNewUser(profile.get(),request)) {
				authResponse=loginUtilServices.executeOTPForNewLogin(request,profile.get(),authResponse);
				if(null!=authResponse.getMessageCode() && !authResponse.getMessageCode().isEmpty() && authResponse.getMessageCode().equals(ErrorMessageCode.ERR_MESSAGE_29)) {
					return ResponseEntity.ok(authResponse);
				}
			}
			String token = loginUtilServices.extractBearerToken(httpRequest);
			boolean loginOtpValidated=loginUtilServices.validateLoginOtpToken(token,profile.get().getPrflId(),device,location);
			if(!loginOtpValidated && null!=request.getLoginOtp() && !request.getLoginOtp().isEmpty()) {
	              genericService.validateOTP(request.getSessionId(), request.getOtpId(), request.getLoginOtp());
	              loginOtpValidated=true;
				}
			if(!loginOtpValidated) {
			loginUtilServices.matchPassword(profile.get(), request.getPassword(), device, location);
			}
			if(profile.get().isOtpLogin() && request.getLoginOtp().isEmpty()) {
				String sessionId=UUID.randomUUID().toString();	
				List<String> userIdList=new ArrayList<>();
				userIdList.add(profile.get().getPrflId());
				CreateOtpResponse createOtpResponse=genericService.createOTP(sessionId, userIdList, false, true);
				authResponse.setCreateOtpResponse(createOtpResponse);
				authResponse.setMessage(createOtpResponse.getMessage());
				authResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_72);
				 return ResponseEntity.ok(authResponse);
			}
			accountDetails = genericService.fromJson(
					profile.get().getPrflAcountDetails(), new TypeReference<List<ProfileAccountDetails>>() {
					});
			if(accountDetails.isEmpty()) {
				throw new BusinessException(ErrorMessage.ERR_MESSAGE_55,ErrorMessageCode.ERR_MESSAGE_55);
			}
			if(loginUtilServices.hasMultipleAccounts(accountDetails,profile.get(),request.getPassword(),device,location, loginOtpValidated)) {
				authResponse.setAccessToken(loginUtilServices.createAccestokenForLoginOtpValidation(profile.get().getPrflId(),loginOtpValidated,device,location).getAccessToken());
				if(!loginUtilServices.validateDataFromMultipleUserRolePresentOrNot(request,authResponse,accountDetails)) {
					accountDetails =loginUtilServices.createAccountDetailsWithApartmentName(accountDetails);
					 return ResponseEntity.ok(authResponse);
				}
			}
			else {
				ProfileAccountDetails profileAccountDetails=accountDetails.get(0);
				request.setApartmentId(profileAccountDetails.getApartmentId());
				request.setRole(profileAccountDetails.getRole());
				request.setPosition(profileAccountDetails.getPosition());
				String firstFlatId = profileAccountDetails.getFlatDetailsMap().values().stream()
			            .filter(list -> list != null && !list.isEmpty())
			            .map(list -> list.get(0))
			            .findFirst()
			            .orElse(null);
				request.setFlatID(firstFlatId);
			}
			
			authResponse=loginUtilServices.loginUser(profile.get(),authResponse,request, httpRequest,loginOtpValidated);
			if(null!=authResponse.getMessageCode() && authResponse.getMessageCode().equals(ErrorMessageCode.ERR_MESSAGE_72)) {
				throw new BusinessException(authResponse.getMessage(),authResponse.getMessageCode());
			}

			authResponse.setMessage(SuccessMessage.SUCC_MESSAGE_66);
			authResponse.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_01);
			if (request.isWeb()) {
		        ResponseCookie cookie = ResponseCookie.from("refresh_token", authResponse.getRefreshToken())
		                .httpOnly(true)
		                .secure(true)
		                .path("/auth")
		                .maxAge(7 * 24 * 60 * 60)
		                .sameSite("None") 
		                .build();

		        httpResponse.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
		        authResponse.setRefreshToken(null);
		    }
		   return ResponseEntity.ok(authResponse);}}
		catch (BusinessException e) {
			authResponse.setMessage(e.getErrorMessage());
			authResponse.setMessageCode(e.getErrorMessageCode());
			return ResponseEntity.ok(authResponse);
		}
		
		catch (Exception e) {
			e.printStackTrace();
			authResponse.setMessage(ErrorMessage.ERR_MESSAGE_33);
			authResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_33);
			return ResponseEntity.ok(authResponse);
		}
		return null;
	}

	
	
	@PostMapping("/refreshToken")
    public ResponseEntity<AuthTokenResponse> refreshToken(
            @CookieValue(name = "refresh_token", required = false) String cookieRefreshToken,
            @RequestBody(required = false) RefreshTokenRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) throws BusinessException {

        // 1. Detect platform: Web sends refresh_token via HttpOnly cookie; Mobile sends it in JSON body
        boolean isWeb = (cookieRefreshToken != null && !cookieRefreshToken.isBlank());
        String incomingRefreshToken = isWeb
                ? cookieRefreshToken
                : (request != null ? request.getRefreshToken() : null);

        if (incomingRefreshToken == null || incomingRefreshToken.isBlank()) {
            throw new BadCredentialsException("Refresh token is missing. Please login again.");
        }

        // 2. Extract device and IP from HttpServletRequest
        String device = loginUtilServices.extractDevice(httpRequest);
        String locationIp =  httpRequest.getRemoteAddr();

        // 3. Validate, rotate refresh token in DB, and generate new Access + Refresh tokens
        AuthTokenResponse authResponse = loginServiceImpl.refreshAccessToken(
                incomingRefreshToken,
                device,
                locationIp,request.isWeb() 
        );

        // 4. Web vs. Mobile response handling
        if (isWeb) {
            ResponseCookie cookie = ResponseCookie.from("refresh_token", authResponse.getRefreshToken())
                    .httpOnly(true)
                    .secure(true)
                    .path("/auth") // Matches /auth/refreshToken and /auth/logout
                    .maxAge(7 * 24 * 60 * 60)
                    .sameSite("None") // Use "Lax" if frontend and backend share the exact same root domain
                    .build();

            httpResponse.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

            authResponse.setRefreshToken(null);
        }

        return ResponseEntity.ok(authResponse);
    }
	
	@PostMapping("/signOut")
    public ResponseEntity<AuthTokenResponse> signOut(
    		@CookieValue(name = "refresh_token", required = false) String cookieRefreshToken,
            @RequestBody(required = false) SignOutRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) throws BusinessException {
	    AuthTokenResponse authResponse= new AuthTokenResponse();
	    boolean isWeb = (cookieRefreshToken != null && !cookieRefreshToken.isBlank());
	    String device=loginUtilServices.extractDevice(httpRequest);
	    String incomingRefreshToken = isWeb
                ? cookieRefreshToken
                : (request != null ? request.getIncomingRefreshToken() : null);
	    try {
	    	authResponse= loginServiceImpl.signOut(incomingRefreshToken, device);
	    	if(null==authResponse) {
	    		authResponse= new AuthTokenResponse();
	    		authResponse.setMessage(ErrorMessage.ERR_MESSAGE_71);
			    authResponse.setMessage(ErrorMessageCode.ERR_MESSAGE_71);
	    	}
	    }
	    catch (Exception e) {
		    authResponse.setMessage(ErrorMessage.ERR_MESSAGE_71);
		    authResponse.setMessage(ErrorMessageCode.ERR_MESSAGE_71);
		}
		 return ResponseEntity.ok(authResponse);

	}
}