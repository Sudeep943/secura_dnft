package com.secura.dnft.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.secura.dnft.dao.ProfileRepository;
import com.secura.dnft.dao.SecuraLoginLogRepository;
import com.secura.dnft.entity.Profile;
import com.secura.dnft.entity.ProfileAccount;
import com.secura.dnft.entity.SecuraLoginLog;
import com.secura.dnft.generic.bean.ErrorMessage;
import com.secura.dnft.generic.bean.ErrorMessageCode;
import com.secura.dnft.generic.bean.SuccessMessage;
import com.secura.dnft.generic.bean.SuccessMessageCode;
import com.secura.dnft.interfaceservice.LoginServiceInterface;
import com.secura.dnft.request.response.LoginRequest;
import com.secura.dnft.security.AuthCryptoUtil;
import com.secura.dnft.security.AuthTokenResponse;
import com.secura.dnft.security.BadCredentialsException;
import com.secura.dnft.security.BusinessException;
import com.secura.dnft.security.JwtUserClaims;
import com.secura.dnft.security.JwtUtilServices;


@Service
public class LoginServiceImpl  implements LoginServiceInterface{

	
	@Autowired
	ProfileServices profileServices;
	
	@Autowired
	ProfileRepository profileRepository;
	
	@Autowired
	AuthCryptoUtil authCryptoUtil;
	
	@Autowired
    SecuraLoginLogRepository loginLogRepository;
	
	
	@Autowired
	JwtUtilServices jwtUtil;
	
	
	@Autowired
	GenericService genericService;
	
	@Override
	public AuthTokenResponse authenticateUser(String profileId, String password,String device, String locationIp,String apartmentId,String role,String position,String flatId,boolean isWeb, boolean newUser,boolean loginOtpValidated) throws BusinessException {
		// TODO Auto-generated method stub
		
		if (!loginOtpValidated && (profileId == null || profileId.isBlank() || password == null || password.isBlank())) {
            throw new BadCredentialsException ("Wrong Credentials. Please try With correct Credentials");
        }
        String sanitizedProfileId = profileId.trim();
        
     // 2. Fetch profile via ProfileServices
        Profile profile = profileServices.getProfileEntity(sanitizedProfileId);
        
        
        String encryptedInputPassword = authCryptoUtil.encrypt(password);
        String storedEncryptedPassword = profile.getPassword();
        boolean isMatched=false;
        if(!newUser) {
        	if(!loginOtpValidated) {
        	 isMatched = storedEncryptedPassword != null && MessageDigest.isEqual(
                     encryptedInputPassword.getBytes(StandardCharsets.UTF_8),
                     storedEncryptedPassword.getBytes(StandardCharsets.UTF_8)
             );
        	}
        	 else {
             	isMatched=true;
             }
        }
        else {
        	isMatched=true;
        }
        Optional<SecuraLoginLog> logEntry = loginLogRepository.findByProfileIdAndDevice(profileId,device);
    	if(logEntry.isPresent()) {
    		if(logEntry.get().getLoginAttempt()>=3) {
    			  throw new BusinessException(ErrorMessage.ERR_MESSAGE_69,ErrorMessageCode.ERR_MESSAGE_69);
    		}
    	}
        if (!isMatched) {
          pushLoginDetailsToLoginDB(sanitizedProfileId,  null, device, locationIp,true);
            throw new BusinessException(ErrorMessage.ERR_MESSAGE_31,ErrorMessageCode.ERR_MESSAGE_31);
        }
        	
        String accessToken = jwtUtil.generateAccessToken(
                sanitizedProfileId,
                apartmentId,
                role,
                position,
                flatId // Safely omitted by JwtUtil if null
        );
        String refreshToken = jwtUtil.generateRefreshToken(sanitizedProfileId, apartmentId,
                role,
                position,
                flatId);
        
       
        pushLoginDetailsToLoginDB(sanitizedProfileId,  refreshToken, device, locationIp,false);
        return new AuthTokenResponse(
                accessToken,
                refreshToken,
                "Bearer"
        );
		
	}

	@Override
	public void getAllProfiles(String profileId) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void pushLoginDetailsToLoginDB(String profileId, String refreshToken, String device, String locationIp, boolean failedLogin) {
		// TODO Auto-generated method stub
		LocalDateTime now = LocalDateTime.now();
		String sessionId = UUID.randomUUID().toString();
		Instant expiryDate = Instant.now().plus(7, ChronoUnit.DAYS);
		
		SecuraLoginLog logEntry = loginLogRepository.findByProfileIdAndDevice(profileId,device)
		        .orElseGet(() -> new SecuraLoginLog(
		                profileId,
		                sessionId,
		                device,
		                locationIp,
		                now,        // creatTs
		                now,        // lastUpdtTs
		                0,          // loginAttempt
		                refreshToken,
		                false,      // revoked
		                expiryDate  // expiryDate
		        ));

		// Update fields in case an existing record was found by profileId
		logEntry.setSessionId(sessionId);
		logEntry.setRefreshToken(refreshToken);
		logEntry.setDevice(device);
		logEntry.setLocationIp(locationIp);
		if(failedLogin) {
			logEntry.setLoginAttempt(logEntry.getLoginAttempt()+1); 
		}
		else {
		logEntry.setLoginAttempt(0);
		}// Reset failed attempts on successful login
		logEntry.setLastUpdtTs(now);
		logEntry.setRevoked(false);
		logEntry.setExpiryDate(expiryDate);
        loginLogRepository.save(logEntry);
	}

	@Override
	public void createMultipleLoginProfileResponse(ProfileAccount prflAccount) {
		// TODO Auto-generated method stub
		
	}


	@Override
	public void loginUser(LoginRequest loginRequest) throws BusinessException {
		// TODO Auto-generated method stub
		
	}
	
	
	@Override
	@Transactional
	public AuthTokenResponse refreshAccessToken(
	        String incomingRefreshToken,
	        String device,
	        String locationIp,boolean isWeb 
	) throws BusinessException {

	    // 1. Validate JWT signature, expiry, and verify tokenType == "REFRESH"
	    if (incomingRefreshToken == null || incomingRefreshToken.isBlank()
	            || !jwtUtil.validateRefreshToken(incomingRefreshToken)) {
	        throw new BadCredentialsException("Invalid or expired refresh token. Please login again.");
	    }

	    // 2. Look up token in secura_login_log
	    SecuraLoginLog loginLog = loginLogRepository.findByRefreshToken(incomingRefreshToken)
	            .orElseThrow(() -> new BadCredentialsException("Refresh token not recognized. Please login again."));
            if(!device.equals(loginLog.getDevice())) {
            	new BadCredentialsException("New Device Logged In. Invalid Refresh Token For the Device Requested.");
               }
	    // 3. Replay attack protection: if token was already revoked, invalidate the entire session
	    if (loginLog.isRevoked()) {
	        loginLogRepository.revokeAllBySessionId(loginLog.getSessionId());
	        throw new BadCredentialsException("Refresh token was already used or revoked. Session terminated.");
	    }

	    // 4. Check DB expiration timestamp
	    if (loginLog.getExpiryDate() != null && loginLog.getExpiryDate().isBefore(Instant.now())) {
	        loginLog.setRevoked(true);
	        loginLogRepository.save(loginLog);
	        throw new BadCredentialsException("Refresh token expired. Please login again.");
	    }

	    // 5. Re-fetch Profile to verify account status and pull latest claims
	    String profileId = loginLog.getProfileId();

	    // 6. Rotate tokens: revoke old DB row and save new refresh token under the same sessionId
	    loginLog.setRevoked(true);
	    loginLogRepository.save(loginLog);
	    JwtUserClaims jwtUserClaims=jwtUtil.extractAllUserClaims(incomingRefreshToken);
	    String newAccessToken = jwtUtil.generateAccessToken(
	    		jwtUserClaims.getProfileId(),
	    		jwtUserClaims.getApartmentId(),
	    		jwtUserClaims.getRole(),
	    		jwtUserClaims.getPosition(),
	    		jwtUserClaims.getFlatId()
	    );
	    
	    String newRefreshToken = jwtUtil.generateRefreshToken(jwtUserClaims.getProfileId(),
	    		jwtUserClaims.getApartmentId(),
	    		jwtUserClaims.getRole(),
	    		jwtUserClaims.getPosition(),
	    		jwtUserClaims.getFlatId());

	    pushLoginDetailsToLoginDB(
	            profileId,
	            newRefreshToken,
	            device,
	            locationIp,false
	    );

	    return new AuthTokenResponse(newAccessToken, newRefreshToken, "Bearer");
	}

	@Override
	public AuthTokenResponse signOut(String incomingRefreshToken, String device) throws BusinessException {
		// TODO Auto-generated method stub
	    AuthTokenResponse authResponse= new AuthTokenResponse();
	    Optional<SecuraLoginLog> loginLogOptional = loginLogRepository.findByRefreshToken(incomingRefreshToken);
	    if(loginLogOptional.isPresent()) {
	    	SecuraLoginLog loginLog=loginLogOptional.get();
	    	if(loginLog.getDevice().equals(device)) {
	    		loginLogRepository.delete(loginLog);
	    		authResponse.setMessage(SuccessMessage.SUCC_MESSAGE_67);
			    authResponse.setMessageCode(SuccessMessageCode.SUCC_MESSAGE_67);
			    return authResponse;
	    }
		}
		return null;
	}
	
	@Override
	public AuthTokenResponse createAccestokenForLoginOtpValidation(String sanitizedProfileId,boolean loginOtpValidated,String device, String locationIp) throws BusinessException {
		String accessToken = jwtUtil.generateTempLoginOTPToken(
                sanitizedProfileId,
                loginOtpValidated,
                device,
                locationIp
        );
		return new AuthTokenResponse(
                accessToken,
                null,
                "Bearer"
        );
	
	}
	
	@Override
	public boolean validateLoginOtpToken(String token,String sanitizedProfileId,String device, String locationIp) throws BusinessException {
	if(null==token || token.isEmpty()) {
		return false;
	}
		return jwtUtil.valdiateLoginOtp(token,
                sanitizedProfileId,
                device,
                locationIp
        );
		
	
	}


	
}
