// Package declaration → groups related classes together.
package com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google.config;

import com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google.service.CustomOAuth2UserService; // Custom service for handling OAuth2 user info.
import org.springframework.beans.factory.annotation.Autowired;              // Allows dependency injection.
import org.springframework.context.annotation.Bean;                        // Marks a method as a Spring bean.
import org.springframework.context.annotation.Configuration;               // Marks this class as a Spring configuration class.
import org.springframework.security.config.annotation.web.builders.HttpSecurity; // Used to configure HTTP security.
import org.springframework.security.web.SecurityFilterChain;                // Defines the security filter chain.


// @Configuration → Marks this class as a Spring configuration class.
// Spring Boot will automatically detect and load it at startup.
@Configuration
public class SecurityConfig {

    // Inject custom OAuth2 user service
    @Autowired
    private CustomOAuth2UserService customOAuth2UserService;

    // ================================
    // Security Filter Chain
    // ================================
    // Defines how HTTP requests are secured in the application.
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // ================================
                // Authorization Rules
                // ================================
                .authorizeHttpRequests(auth -> auth
                        // Public endpoints → accessible without authentication
                        .requestMatchers("/", "/oauth2/**", "/login/**", "/error").permitAll()
                        // All other endpoints require authentication
                        .anyRequest().authenticated()
                )

                // ================================
                // OAuth2 Login Configuration
                // ================================
                .oauth2Login(oauth2 -> oauth2
                        // Redirect user to /welcome after successful login
                        .defaultSuccessUrl("/welcome", true)
                        // Use custom service to process user info from provider (GitHub/Google)
                        .userInfoEndpoint(userInfo -> userInfo
                                .userService(customOAuth2UserService))
                )

                // ================================
                // Logout Configuration
                // ================================
                .logout(logout -> logout
                        // Redirect user to home page after logout
                        .logoutSuccessUrl("/")
                        .permitAll()
                )

                // Build and return the security filter chain
                .build();
    }
}