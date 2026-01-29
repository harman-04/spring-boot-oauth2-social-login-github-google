// Package declaration → groups related classes together.
package com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google.repository;

import com.springsecurity.OAuth2_Authentication_with_Spring_and_Github_and_Google.model.UserInfo; // Import the UserInfo entity.
import org.springframework.data.jpa.repository.JpaRepository;              // Provides CRUD operations and query methods for JPA entities.
import org.springframework.stereotype.Repository;                         // Marks this interface as a Spring-managed repository bean.

import java.util.Optional; // Represents a container object that may or may not contain a value.

// @Repository → Marks this interface as a Spring Data repository.
// Spring will automatically detect it and create a proxy implementation at runtime.
@Repository
public interface UserInfoRepository extends JpaRepository<UserInfo, Long> {
    // ================================
    // Custom Finder Method
    // ================================
    // findByEmail(String email) → Custom query method.
    // Spring Data JPA automatically generates the query based on method name.
    // Equivalent SQL: SELECT * FROM user_info WHERE email = ?;
    //
    // Return type: Optional<UserInfo>
    // - Optional is used to avoid null pointer exceptions.
    // - If a user with the given email exists → returns Optional containing UserInfo.
    // - If not → returns Optional.empty().
    Optional<UserInfo> findByEmail(String email);
}