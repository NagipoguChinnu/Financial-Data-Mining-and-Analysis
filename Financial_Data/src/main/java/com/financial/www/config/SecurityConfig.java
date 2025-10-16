package com.financial.www.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

@Configuration
public class SecurityConfig {

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
	    http
	        // CSRF is enabled by default
	        .csrf(csrf -> csrf
	            .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()) // make token accessible to Thymeleaf
	        )
	        .authorizeHttpRequests(auth -> auth
	                .anyRequest().permitAll()
	            )
	            
	            // Disable form login since no authentication is needed
	            .formLogin(form -> form.disable())
	            
	            // Disable logout (optional)
	            .logout(logout -> logout.disable());

	    return http.build();
	}

}