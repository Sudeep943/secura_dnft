package com.secura.dnft.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.secura.dnft.interfaceservice.LoginServiceInterface;
import com.secura.dnft.request.response.LoginRequest;
import com.secura.dnft.security.BusinessException;
import com.secura.dnft.service.LoginServiceImpl;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;


	@RestController
	@RequestMapping("/auths")
	@RequiredArgsConstructor
	public class AuthController {

	   LoginServiceInterface loginService = new LoginServiceImpl();

	   // @PostMapping("/loginUser")
//	    public ResponseEntity<?> authenticate(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) throws BusinessException {
//	    	String device = httpRequest.getHeader("User-Agent");
//	        String locationIp = extractClientIp(httpRequest);
//	        
//	        boolean isAuthenticated = loginService.authenticateUser(
//	                request.getUsername(),
//	                request.getPassword(),device,locationIp	
//	        );
//	        
//	        if(isAuthenticated) {
//	        	
//	        	
//	        }
//	        else {
//	        	return ResponseEntity
//	                    .status(HttpStatus.UNAUTHORIZED) // 401
//	                    .body(Map.of(
//	                            "authenticated", false,
//	                            "message", "Wrong Credentials. Please try With correct Credentials"
//	                    ));
//	        }
//
//	        return ResponseEntity.ok(Map.of(
//	                "authenticated", isAuthenticated,
//	                "message", "Credentials verified"
//	        ));
//	    }
	    
	    private String extractClientIp(HttpServletRequest request) {
	        String forwardedFor = request.getHeader("X-Forwarded-For");
	        if (forwardedFor != null && !forwardedFor.isBlank()) {
	            return forwardedFor.split(",")[0].trim(); // Handles Cloud Run / Load Balancer proxy IP
	        }
	        return request.getRemoteAddr();
	    }
}
