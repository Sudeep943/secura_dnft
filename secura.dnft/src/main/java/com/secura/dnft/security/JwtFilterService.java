package com.secura.dnft.security;

import java.io.IOException;
import java.util.Collections;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class JwtFilterService  extends OncePerRequestFilter {

	private final JwtUtilServices jwtUtil;

    public JwtFilterService(JwtUtilServices jwtUtil) {
        this.jwtUtil = jwtUtil;
    }
    
	  @Override
	    protected void doFilterInternal(
	            HttpServletRequest request,
	            HttpServletResponse response,
	            FilterChain filterChain
	    ) throws ServletException, IOException {

	        String header = request.getHeader("Authorization");

	        if (header != null && header.startsWith("Bearer ")) {

	            String token = header.substring(7);

	            if (jwtUtil.validateAccessToken(token)) {

	                String userId = jwtUtil.extractProfileId(token);

	                UsernamePasswordAuthenticationToken auth =
	                        new UsernamePasswordAuthenticationToken(
	                        		userId,
	                                null,
	                                Collections.emptyList()
	                        );

	                auth.setDetails(
	                        new WebAuthenticationDetailsSource().buildDetails(request)
	                );

	                SecurityContextHolder.getContext().setAuthentication(auth);
	            }
	        }

	        filterChain.doFilter(request, response);
	    }
	    
	    @Override
	    protected boolean shouldNotFilter(HttpServletRequest request) {
	        String path = request.getServletPath();
	        return path.startsWith("/publicapis/")
	            || path.startsWith("/auth/")
	            || path.startsWith("/attendance/");
	    }
}
