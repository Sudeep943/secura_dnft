package com.secura.dnft.generic.util;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.secura.dnft.request.response.GenericHeader;
import com.secura.dnft.security.JwtUserClaims;
import com.secura.dnft.security.JwtUtil;
import com.secura.dnft.security.JwtUtilServices;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class GenericHeaderResolver {

    private final JwtUtilServices jwtUtil;

    public GenericHeaderResolver(JwtUtilServices jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    public GenericHeader resolveFromToken(GenericHeader existingHeader) {
        GenericHeader header = (existingHeader != null) ? existingHeader : new GenericHeader();

        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attributes != null) {
            HttpServletRequest httpRequest = attributes.getRequest();
            String authHeader = httpRequest.getHeader(HttpHeaders.AUTHORIZATION);

            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                JwtUserClaims claims = jwtUtil.extractAllUserClaims(token);

                header.setUserId(claims.getUserId());
                header.setApartmentId(claims.getApartmentId());
                header.setRole(claims.getRole());
                header.setPosition(claims.getPosition());
                header.setFlatNo(claims.getFlatId());
            }
        }

        return header;
    }
}