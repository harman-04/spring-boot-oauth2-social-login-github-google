// Package declaration → groups related classes together.
package com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google.service;

import com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google.model.UserInfo;       // Entity representing user data in DB.
import com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google.repository.UserInfoRepository; // Repository for persisting user info.
import lombok.RequiredArgsConstructor;                                                      // Lombok → generates constructor for final fields.
import org.springframework.core.ParameterizedTypeReference;                                 // Helps parse generic API responses.
import org.springframework.http.*;                                                          // HTTP request/response classes.
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;        // Default service for loading OAuth2 user info.
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;               // Represents OAuth2 login request.
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;              // Exception for OAuth2 authentication errors.
import org.springframework.security.oauth2.core.user.OAuth2User;                            // Represents authenticated OAuth2 user.
import org.springframework.stereotype.Service;                                              // Marks this class as a Spring-managed service bean.
import org.springframework.web.client.RestTemplate;                                         // Used to make REST API calls.

import java.util.Collections;   // Utility for immutable collections.
import java.util.List;          // List collection type.
import java.util.Map;           // Map collection type.
import java.util.Optional;      // Represents a container object that may or may not contain a value.

// @Service → Marks this class as a Spring service.
// @RequiredArgsConstructor → Lombok generates constructor for final fields (dependency injection).
@Service
@RequiredArgsConstructor
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private final UserInfoRepository userInfoRepository; // Repository for saving/finding users.
    private final RestTemplate restTemplate;             // Used to call GitHub API for email.

    // ================================
    // Override loadUser()
    // ================================
    // This method is called automatically when a user logs in via OAuth2 (GitHub,Google).
    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        // Load user info from provider (GitHub/Google/etc.)
        OAuth2User oAuth2User = super.loadUser(userRequest);

        // Extract email from OAuth2 response
        String email = oAuth2User.getAttribute("email");

        // GitHub often does not return email directly → fetch via GitHub API
        if (email == null && "github".equals(userRequest.getClientRegistration().getRegistrationId())) {
            email = fetchGithubEmail(userRequest.getAccessToken().getTokenValue());
//            System.out.println("github fetched email : " + email); // for debugging email is extracted or not .
        }

        // Extract name → fallback to "login" if missing
        String name = oAuth2User.getAttribute("name");
        if (name == null) {
            name = oAuth2User.getAttribute("login");
        }

        // Provider (e.g., "github", "google")
        String provider = userRequest.getClientRegistration().getRegistrationId();

        // Provider ID → unique identifier from OAuth2 provider
        Object providerIdObj = oAuth2User.getAttribute("sub"); // Google uses "sub"
        if (providerIdObj == null) {
            providerIdObj = oAuth2User.getAttribute("id");     // GitHub uses "id"
        }
        String providerId = String.valueOf(providerIdObj);

        // Avatar URL → fallback between Google ("picture") and GitHub ("avatar_url")
        String avatarUrl = oAuth2User.getAttribute("picture");
        if (avatarUrl == null) {
            avatarUrl = oAuth2User.getAttribute("avatar_url");
        }

        // Check if user already exists in DB
        Optional<UserInfo> userInfoOptional = userInfoRepository.findByEmail(email);

        // If new user → save to DB
        if (userInfoOptional.isEmpty()) {
            UserInfo userInfo = UserInfo.builder()
                    .name(name)
                    .email(email)
                    .provider(provider)
                    .providerId(providerId)
                    .avatarUrl(avatarUrl)
                    .roles("ROLE_USER") // Default role
                    .build();
            userInfoRepository.save(userInfo);
            System.out.println("New Social User Saved!");
        }

        // Return OAuth2User → Spring Security uses this for authentication
        return oAuth2User;
    }

    // ================================
    // Fetch GitHub Email (API Call)
    // ================================
    // GitHub requires a separate API call to fetch user emails.
    // Method to fetch GitHub user's email using their OAuth2 access token.
    private String fetchGithubEmail(String token) {
        // ================================
        // Step 1: Prepare HTTP Headers
        // ================================
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token); // Add access token to Authorization header → "Authorization: Bearer <token>"
        headers.set("User-Agent", "Spring-Boot-OAuth2-App"); // GitHub requires a User-Agent header for API calls.
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON)); // Expect JSON response.

        // Wrap headers in an HttpEntity (used for REST calls).
        HttpEntity<String> entity = new HttpEntity<>(null, headers);

        try {
            // ================================
            // Step 2: Call GitHub API
            // ================================
            // GitHub endpoint: https://api.github.com/user/emails
            // This returns a list of email objects for the authenticated user.
            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    "https://api.github.com/user/emails", // API endpoint
                    HttpMethod.GET,                       // HTTP method
                    entity,                               // Request entity with headers
                    new ParameterizedTypeReference<List<Map<String, Object>>>() {} // Response type → List of Maps
            );

            // ================================
            // Step 3: Extract Emails from Response
            // ================================
            List<Map<String, Object>> emails = response.getBody();

            if (emails != null && !emails.isEmpty()) {
                // Each email object looks like:
                // {
                //   "email": "user@example.com",
                //   "primary": true,
                //   "verified": true,
                //   "visibility": "public"
                // }

                // Return primary email if available, else fallback to first email in list.
                return emails.stream()
                        .filter(e -> Boolean.TRUE.equals(e.get("primary"))) // Find primary email
                        .map(e -> (String) e.get("email"))                  // Extract "email" field
                        .findFirst()
                        .orElse((String) emails.get(0).get("email"));       // Fallback → first email
            }
        } catch (Exception e) {
            // ================================
            // Step 4: Error Handling
            // ================================
            System.out.println("Error fetching github email: " + e.getMessage());
        }

        // If no email found or error occurred → return null.
        return null;
    }
}