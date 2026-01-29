// Package declaration → groups related classes together.
package com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google.model;

import jakarta.persistence.Entity;             // Marks this class as a JPA entity (mapped to a database table).
import jakarta.persistence.GeneratedValue;     // Used for auto-generating primary key values.
import jakarta.persistence.GenerationType;     // Defines how primary key values are generated.
import jakarta.persistence.Id;                 // Marks the primary key field.
import lombok.AllArgsConstructor;              // Lombok → generates constructor with all fields.
import lombok.Builder;                         // Lombok → enables builder pattern for object creation.
import lombok.Data;                            // Lombok → generates getters, setters, toString, equals, hashCode.
import lombok.NoArgsConstructor;               // Lombok → generates default no-argument constructor.

// @Entity → Marks this class as a JPA entity (will be mapped to a table in the database).
// @Data → Lombok generates boilerplate code (getters/setters, equals, hashCode, toString).
// @AllArgsConstructor → Constructor with all fields.
// @NoArgsConstructor → Default constructor.
// @Builder → Enables builder pattern for creating objects in a readable way.
@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserInfo {

    // ================================
    // Primary Key (id)
    // ================================
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // @Id → Marks this field as the primary key.
    // @GeneratedValue(strategy = GenerationType.IDENTITY) → Auto-increment ID in the database.
    private Long id;

    // ================================
    // User's Name
    // ================================
    // Stores the user's display name (from GitHub profile or custom registration).
    private String name;

    // ================================
    // User's Email
    // ================================
    // Stores the user's email address.
    // Often retrieved from GitHub OAuth2 response.
    private String email;

    // ================================
    // OAuth2 Provider
    // ================================
    // Identifies which provider was used for authentication (e.g., "github", "google").
    private String provider;

    // ================================
    // Provider ID
    // ================================
    // Stores the unique identifier assigned by the OAuth2 provider (e.g., GitHub user ID).
    private String providerId;

    // ================================
    // Avatar URL
    // ================================
    // Stores the URL of the user's profile picture (from GitHub).
    private String avatarUrl;

    // ================================
    // Roles
    // ================================
    // Stores user roles (e.g., "ROLE_USER", "ROLE_ADMIN").
    // Used for role-based authorization in Spring Security.
    private String roles;
}