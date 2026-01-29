// Package declaration → groups related classes together.
package com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal; // Injects the currently authenticated user into controller methods.
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;            // Represents the authenticated OAuth2 user (GitHub/Google/etc.).
import org.springframework.stereotype.Controller;                          // Marks this class as a Spring MVC controller (returns views).
import org.springframework.ui.Model;                                       // Used to pass data to the view (Thymeleaf/JSP).
import org.springframework.web.bind.annotation.GetMapping;                 // Maps HTTP GET requests to controller methods.

// @Controller → Marks this class as a Spring MVC controller.
// It returns view names (like "index" or "welcome") instead of JSON responses.
@Controller
public class HomeController {

    // ================================
    // Index Page (Public)
    // ================================
    // GET / → Returns the "index" view.
    // This is the landing page where users can click "Login with GitHub".
    @GetMapping("/")
    public String index() {
        return "index"; // Returns index.html (Thymeleaf template).
    }

    // ================================
    // Welcome Page (Secured)
    // ================================
    // GET /welcome → Returns the "welcome" view.
    // Displays user info after successful OAuth2 login.

    // @AuthenticationPrincipal annotation is a convenient way to inject the currently logged-in user's details directly
    // into your controller methods.
    // Instead of manually fetching the Authentication object from the SecurityContextHolder, Spring resolves this
    // annotation automatically during the request, making your code cleaner and more readable.
    // Note: While @AuthenticationPrincipal provides the user data, // OAuth2AuthenticationToken is used
    // here to also capture the Provider ID (GitHub/Google).
    @GetMapping("/welcome")
//    public String welcome(Model model, @AuthenticationPrincipal OAuth2User principal) {
    public String welcome(Model model,  OAuth2AuthenticationToken authentication) {
        // If user is not authenticated → redirect back to index page.
        if (authentication == null) {
            return "redirect:/";
        }

        OAuth2User principal = authentication.getPrincipal();

        // Extract user's display name.
        // GitHub may not provide "name", so fallback to "login" (GitHub username).
        String name = principal.getAttribute("name");
        if (name == null) {
            name = principal.getAttribute("login");
        }

        // Extract user's avatar/profile picture.
        // Google returns "picture", GitHub returns "avatar_url".
        String avatar = principal.getAttribute("picture");
        if (avatar == null) {
            avatar = principal.getAttribute("avatar_url");
        }

        // Extract provider (GitHub/Google/etc.).
        // Note: Some providers may not directly return "provider" attribute,
        // but you can enrich this via CustomOAuth2UserService if needed.
        String provider = authentication.getAuthorizedClientRegistrationId();

        // Add attributes to the model → passed to Thymeleaf template.
        model.addAttribute("name", name);
        model.addAttribute("avatar", avatar);
        model.addAttribute("provider", provider);

        // Return welcome.html (Thymeleaf template).
        return "welcome";
    }
}