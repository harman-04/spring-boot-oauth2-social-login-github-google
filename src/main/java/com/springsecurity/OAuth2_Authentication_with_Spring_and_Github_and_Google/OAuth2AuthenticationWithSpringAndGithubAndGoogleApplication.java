// Package declaration → groups related classes together.
package com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google;

import org.springframework.boot.SpringApplication;             // Provides a way to launch the Spring Boot application.
import org.springframework.boot.autoconfigure.SpringBootApplication; // Marks this class as the main Spring Boot app.
import org.springframework.context.annotation.Bean;           // Used to define Spring-managed beans.
import org.springframework.web.client.RestTemplate;           // Utility for making REST API calls (used for GitHub email fetch).

// @SpringBootApplication → This is a special annotation that combines three important features:
// 1. @Configuration → Allows defining beans and configuration inside this class.
// 2. @EnableAutoConfiguration → Automatically configures Spring Boot based on dependencies (Web, Security, JPA, OAuth2, etc.).
// 3. @ComponentScan → Automatically scans the package and sub-packages for Spring components (@Controller, @Service, @Repository, etc.).
//
// In short: It tells Spring Boot "This is the main application class, start everything from here."
@SpringBootApplication
public class OAuth2AuthenticationWithSpringAndGithubAndGoogleApplication {

    // ================================
    // Main Method → Entry Point
    // ================================
    // When you run this method, Spring Boot starts:
    // - Creates an application context (Spring container).
    // - Configures beans (like SecurityConfig, CustomOAuth2UserService).
    // - Loads controllers (like HomeController).
    // - Starts an embedded server (Tomcat by default).
    // - Applies Spring Security configuration (OAuth2 login with GitHub).
    // - Makes your endpoints (/, /welcome, /login/**, /oauth2/**) available.
    public static void main(String[] args) {
        SpringApplication.run(OAuth2AuthenticationWithSpringAndGithubAndGoogleApplication.class, args);
    }

    // ================================
    // RestTemplate Bean
    // ================================
    // RestTemplate → A Spring utility for making REST API calls.
    // In this project, it is used in CustomOAuth2UserService.fetchGithubEmail()
    // to call GitHub’s API (https://api.github.com/user/emails) and fetch user email.
    //
    // @Bean → Registers RestTemplate as a Spring-managed bean.
    // This allows it to be injected into other classes using @Autowired or constructor injection.
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}