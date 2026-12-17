package com.secura.dnft.security;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;


@Configuration
public class SecurityConfig {

	
    private final JwtFilterService jwtFilter;

//    public SecurityConfig(JwtFilter jwtFilter) {
//        this.jwtFilter = jwtFilter;
//    }
//
//
//	  @Bean 
//	  public SecurityFilterChain filterChain(HttpSecurity http) throws
//	  Exception {
//	  
//	  http .csrf(csrf -> csrf.disable()) .authorizeHttpRequests(auth -> auth
//	  .requestMatchers("/", "/auth/**").permitAll() .anyRequest().authenticated()
//	  ).addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);;
//	  
//	  return http.build(); }
//	
    public SecurityConfig(JwtFilterService jwtFilter) {
        this.jwtFilter = jwtFilter;
    }
    
    

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(Customizer.withDefaults())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/", "/auth/**").permitAll()
                .requestMatchers("/attendance/**").permitAll()
                .requestMatchers("/publicapis/**").permitAll()
                .requestMatchers("/transactionAndReports/**").permitAll()
                .requestMatchers("/email/**").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
//
//    @Bean
//    public CorsConfigurationSource corsConfigurationSource() {
//        CorsConfiguration config = new CorsConfiguration();
//
//        config.setAllowedOrigins(List.of(
//            "https://securadnftflutterui-production.up.railway.app",
//            "http://localhost:3000",
//            "http://localhost:5000",
//            "http://localhost:8080",
//            "http://localhost:61404",
//            "https://secura-web-519f5.web.app",
//            "https://dnfaoa.org",
//            "https://www.dnfaoa.org",
//            "https://securadnft-api-380953428736.asia-south1.run.app"        ));
//
//        config.setAllowedMethods(List.of(
//            "GET", "POST", "PUT", "DELETE", "OPTIONS"
//        ));
//
//        config.setAllowedHeaders(List.of(
//            "Authorization",
//            "Content-Type",
//            "Accept",
//            "Origin",
//            "X-Requested-With"
//        ));
//
//        config.setExposedHeaders(List.of(
//            "Authorization"
//        ));
//
//        config.setAllowCredentials(true);
//
//        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
//        source.registerCorsConfiguration("/**", config);
//        return source;
//    }
//    
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        // 1. Dedicated CORS rule ONLY for Atom payment gateway return/callback (handles Origin: null)
        CorsConfiguration atomConfig = new CorsConfiguration();
        atomConfig.setAllowedOrigins(List.of("*"));
        atomConfig.setAllowedMethods(List.of("GET", "POST", "OPTIONS"));
        atomConfig.setAllowedHeaders(List.of("*"));
        atomConfig.setAllowCredentials(false);

        // 2. Your existing CORS config — completely unchanged
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(List.of(
            "https://securadnftflutterui-production.up.railway.app",
            "http://localhost:3000",
            "http://localhost:5000",
            "http://localhost:8080",
            "http://localhost:61404",
            "https://secura-web-519f5.web.app",
            "https://dnfaoa.org",
            "https://www.dnfaoa.org",
            "https://securadnft-api-380953428736.asia-south1.run.app"
        ));

        config.setAllowedMethods(List.of(
            "GET", "POST", "PUT", "DELETE", "OPTIONS"
        ));

        config.setAllowedHeaders(List.of(
            "Authorization",
            "Content-Type",
            "Accept",
            "Origin",
            "X-Requested-With"
        ));

        config.setExposedHeaders(List.of(
            "Authorization"
        ));

        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/publicapis/atom/**", atomConfig); // Must be registered FIRST
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}