package com.secura.dnft.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;

import com.secura.dnft.bean.ProfileAccountDetails;
import com.secura.dnft.dao.ApartmentRepository;
import com.secura.dnft.dao.ProfileRepository;
import com.secura.dnft.dao.SecuraLoginLogRepository;
import com.secura.dnft.entity.ApartmentMaster;
import com.secura.dnft.entity.Profile;
import com.secura.dnft.entity.SecuraLoginLog;
import com.secura.dnft.generic.bean.ErrorMessage;
import com.secura.dnft.generic.bean.ErrorMessageCode;
import com.secura.dnft.request.response.CreateOtpResponse;
import com.secura.dnft.request.response.LoginRequest;
import com.secura.dnft.security.AuthCryptoUtil;
import com.secura.dnft.security.AuthTokenResponse;
import com.secura.dnft.security.BusinessException;

import jakarta.servlet.http.HttpServletRequest;

@Service
public class LoginUtilServices {

	

	@Autowired
	ProfileRepository profileRepository;
	
	@Autowired
	AuthCryptoUtil authCryptoUtil;
	
	
	@Autowired
	GenericService genericService;
	

	@Autowired
	LoginServiceImpl loginServiceImpl;
	
	@Autowired
	ApartmentRepository apartmentRepository;
	
	@Autowired
    SecuraLoginLogRepository loginLogRepository;
	
	
	public List<ProfileAccountDetails> createAccountDetailsWithApartmentName(List<ProfileAccountDetails> dbAccountDetails){
		for(ProfileAccountDetails details:dbAccountDetails) {
			Optional<ApartmentMaster> apartmentMaster=	apartmentRepository.findById(details.getApartmentId());
			if(apartmentMaster.isPresent()) {
				details.setApartmentName(apartmentMaster.get().getAprmntName());
			}
		}
		return dbAccountDetails;
	}
	
	public boolean matchPassword(Profile profile,String password,String device,String locationIp) throws BusinessException {
		boolean isMatched= false;
		Optional<SecuraLoginLog> logEntry = loginLogRepository.findByProfileIdAndDevice(profile.getPrflId(),device);
    	if(logEntry.isPresent()) {
    		if(logEntry.get().getLoginAttempt()>=3) {
    			  throw new BusinessException(ErrorMessage.ERR_MESSAGE_69,ErrorMessageCode.ERR_MESSAGE_69);
    		}
    	}
		 String encryptedInputPassword = authCryptoUtil.encrypt(password);
	        String storedEncryptedPassword = profile.getPassword();
	   	 isMatched = storedEncryptedPassword != null && MessageDigest.isEqual(
                 encryptedInputPassword.getBytes(StandardCharsets.UTF_8),
                 storedEncryptedPassword.getBytes(StandardCharsets.UTF_8)
         );
	   	 
	   	 if (!isMatched) {
	   		loginServiceImpl.pushLoginDetailsToLoginDB(profile.getPrflId(), null, device, locationIp,true);
	            throw new BusinessException(ErrorMessage.ERR_MESSAGE_31,ErrorMessageCode.ERR_MESSAGE_31);
	        }
		return isMatched;
	}
	
	public boolean hasMultipleAccounts(List<ProfileAccountDetails> accounts,Profile profile,String password,String device,String locationIp,boolean otpLoginValidated) throws BusinessException {
		if(otpLoginValidated|| matchPassword(profile,password,device,locationIp)) {
	    if (accounts == null || accounts.isEmpty()) {
	        return false;
	    }

	    // Condition 1: More than one apartmentId present
	    long distinctApartmentCount = accounts.stream()
	            .map(ProfileAccountDetails::getApartmentId)
	            .filter(Objects::nonNull)
	            .distinct()
	            .count();

	    if (distinctApartmentCount > 1) {
	        return true;
	    }

	    // Condition 2: Any apartmentId has more than one flatDetailsMap entry (multiple roles OR multiple flat numbers)
	    for (ProfileAccountDetails account : accounts) {
	        Map<String, List<String>> flatDetailsMap = account.getFlatDetailsMap();
	        if (flatDetailsMap == null || flatDetailsMap.isEmpty()) {
	            continue;
	        }

	        // Case 2a: More than one role key in flatDetailsMap (e.g., both OWNER and TENANT)
	        if (flatDetailsMap.size() > 1) {
	            return true;
	        }

	        // Case 2b: Single role key, but more than one flat number in its list (e.g., "OWNER": ["2054", "2055"])
	        int totalFlats = flatDetailsMap.values().stream()
	                .filter(Objects::nonNull)
	                .mapToInt(List::size)
	                .sum();

	        if (totalFlats > 1) {
	            return true;
	        }
	    }
		}
	    return false;
	}
	
	
	
	public boolean validateNewUser(Profile profile,LoginRequest request) throws BusinessException {
		boolean newUser= false;
		if(profile.getPassword()==null || profile.getPassword().isEmpty()) {
			if(profile.getPrflEmailAdrss()==null ||profile.getPrflEmailAdrss().isBlank()) {
				throw new BusinessException(ErrorMessage.ERR_MESSAGE_68, ErrorMessageCode.ERR_MESSAGE_68);
			}
			return true;
		}
		
		return newUser;

	}
	
	public AuthTokenResponse executeOTPForNewLogin(LoginRequest request,Profile profile,AuthTokenResponse authResponse) throws BusinessException {
		if(request.getOtp()==null || request.getOtp().isEmpty() || request.getOtpId().isEmpty() || request.getOtpId()==null) {
		String sessionId=UUID.randomUUID().toString();
		List<String> userIdList=new ArrayList<>();
		userIdList.add(profile.getPrflId());
		CreateOtpResponse createOtpResponse=genericService.createOTP(sessionId, userIdList, false, true);
		authResponse.setCreateOtpResponse(createOtpResponse);
		authResponse.setMessage(ErrorMessage.ERR_MESSAGE_29);
		authResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_29);
		}
		else {
			genericService.validateOTP(request.getSessionId(), request.getOtpId(), request.getOtp());
			if(null!=request.getPassword()) {
				String password=authCryptoUtil.encrypt(request.getPassword());
				profile.setPassword(password);
				profileRepository.save(profile);
			}
		}
		return authResponse;

	}
	public boolean validateOTPBasedLogin(Profile profile,LoginRequest request) {
		boolean newUser= false;
		
		return newUser;

	}
	
	public boolean validateDataFromMultipleUserRolePresentOrNot(LoginRequest request,AuthTokenResponse authResponse,List<ProfileAccountDetails> accountDetails) throws BusinessException {
        boolean dataPresent= true;
		if(request.getApartmentId()==null|| request.getApartmentId().isEmpty()) {
			authResponse.setAccountDetails(createAccountDetailsWithApartmentName(accountDetails));
			throw new BusinessException(ErrorMessage.ERR_MESSAGE_66,ErrorMessageCode.ERR_MESSAGE_66);
		}
		if(request.getFlatID()==null || request.getFlatID().isEmpty()) {
			authResponse.setAccountDetails(createAccountDetailsWithApartmentName(accountDetails));
			throw new BusinessException(ErrorMessage.ERR_MESSAGE_66,ErrorMessageCode.ERR_MESSAGE_66);
		}
		if(request.getRole()==null|| request.getRole().isEmpty()) {
			request.setRole(getAccountRole(accountDetails,request.getApartmentId(),request.getFlatID()));
		}
		if(request.getPosition()==null|| request.getPosition().isEmpty()) {
			authResponse.setAccountDetails(createAccountDetailsWithApartmentName(accountDetails));
			throw new BusinessException(ErrorMessage.ERR_MESSAGE_66,ErrorMessageCode.ERR_MESSAGE_66);
		}
		if(request.getUsername()==null|| request.getUsername().isEmpty()) {
			authResponse.setAccountDetails(createAccountDetailsWithApartmentName(accountDetails));
			throw new BusinessException(ErrorMessage.ERR_MESSAGE_66,ErrorMessageCode.ERR_MESSAGE_66);
		}
		return dataPresent;
		
	}
	
	public String getAccountRole(List<ProfileAccountDetails> accountDetails, String apartmentId, String flatID) throws BusinessException {
		String role= null;
		Optional<ProfileAccountDetails> requiredAccountDetails=accountDetails.stream().filter(account->account.getApartmentId().equals(apartmentId)).findFirst();
		if(requiredAccountDetails.isPresent()) {
			if(requiredAccountDetails.get().getRole()!=null && !requiredAccountDetails.get().getRole().isEmpty()) {
				return requiredAccountDetails.get().getRole();
			}
			else{
				for (ProfileAccountDetails account : accountDetails) {
			        // 1. Match the apartmentId
			        if (!apartmentId.equals(account.getApartmentId())) {
			            continue;
			        }

			        Map<String, List<String>> flatDetailsMap = account.getFlatDetailsMap();
			        if (flatDetailsMap == null || flatDetailsMap.isEmpty()) {
			            continue;
			        }

			        // 2. Search each role entry ("OWNER", "TENANT") for the matching flatId
			        for (Map.Entry<String, List<String>> entry : flatDetailsMap.entrySet()) {
			            List<String> flats = entry.getValue();
			            if (flats != null && flats.contains(flatID)) {
			                return entry.getKey(); // Returns "OWNER" or "TENANT"
			            }
			        }
			    }
			}
		}
		else {
			throw new BusinessException(ErrorMessage.ERR_MESSAGE_66,ErrorMessageCode.ERR_MESSAGE_66);
		}
			
		return role;
	}
	public AuthTokenResponse loginUser(Profile profile,AuthTokenResponse authResponse,LoginRequest request, HttpServletRequest httpRequest,boolean loginOtpValidated) throws BusinessException {
		
		if(null!=request.getOtp() && !request.getOtp().isEmpty()) {
			authResponse = loginServiceImpl.authenticateUser(
		            profile.getPrflId(),
		            request.getPassword(),
		            extractDevice(httpRequest),
		            httpRequest.getRemoteAddr(),
		            request.getApartmentId(),
		            request.getRole(),
		            request.getPosition(),
		            request.getFlatID(),
		            request.isWeb(),true,loginOtpValidated
		    );
		}
		else {
			authResponse = loginServiceImpl.authenticateUser(
		            profile.getPrflId(),
		            request.getPassword(),
		            extractDevice(httpRequest),
		            httpRequest.getRemoteAddr(),
		            request.getApartmentId(),
		            request.getRole(),
		            request.getPosition(),
		            request.getFlatID(),
		            request.isWeb(),false,loginOtpValidated
		    );
		}
		if(profile.isOtpLogin() && request.getLoginOtp().isEmpty()) {
		String sessionId=UUID.randomUUID().toString();	
		List<String> userIdList=new ArrayList<>();
		userIdList.add(profile.getPrflId());
		CreateOtpResponse createOtpResponse=genericService.createOTP(sessionId, userIdList, false, true);
		authResponse.setCreateOtpResponse(createOtpResponse);
		authResponse.setMessage(createOtpResponse.getMessage());
		authResponse.setMessageCode(ErrorMessageCode.ERR_MESSAGE_72);
		return authResponse;
		}
//		else if(profile.isOtpLogin() && null!=request.getLoginOtp()){
//			genericService.validateOTP(request.getSessionId(), request.getOtpId(), request.getLoginOtp());
//		}
		return authResponse;
		
	}
	
	
	public String extractDevice(HttpServletRequest request) {
        // 1. Prefer explicit device info sent by Flutter (device_info_plus)
        String customDevice = request.getHeader("X-Device-Info");
        if (customDevice != null && !customDevice.isBlank()) {
            return customDevice.trim();
        }

        // 2. Fallback to standard HTTP User-Agent header
        String userAgent = request.getHeader("User-Agent");
        if (userAgent != null && !userAgent.isBlank()) {
            return userAgent.length() > 250 ? userAgent.substring(0, 250) : userAgent;
        }

        return "Unknown Device";
    }
	
	public AuthTokenResponse createAccestokenForLoginOtpValidation(String sanitizedProfileId,boolean loginOtpValidated,String device, String locationIp) throws BusinessException {
		return loginServiceImpl.createAccestokenForLoginOtpValidation(sanitizedProfileId,loginOtpValidated,device, locationIp);
	
	}
	
	public boolean validateLoginOtpToken(String token,String sanitizedProfileId,String device, String locationIp) throws BusinessException {
		return loginServiceImpl.validateLoginOtpToken(token,sanitizedProfileId,device, locationIp);
	
	}
	
	
	public String extractBearerToken(HttpServletRequest httpRequest) {
	    String authHeader = httpRequest.getHeader(HttpHeaders.AUTHORIZATION);

	    if (authHeader != null && authHeader.regionMatches(true, 0, "Bearer ", 0, 7)) {
	        String token = authHeader.substring(7).trim();
	        return token.isEmpty() ? null : token;
	    }

	    return null;
	}
	
}
