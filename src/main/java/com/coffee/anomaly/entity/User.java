package com.coffee.anomaly.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

/**
 * Entity mapping user accounts in the application database.
 * Used for authentication, tracking discoveries, and mapping roles (e.g. ROLE_USER, ROLE_ADMIN).
 */
@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Unique user account username
    @Column(unique = true, nullable = false)
    private String username;

    // Encrypted password hash (ignored in JSON serialization for safety)
    @JsonIgnore
    @Column(nullable = false)
    private String password;

    // Authorization role (e.g. ROLE_USER, ROLE_ADMIN)
    @Column(nullable = false)
    private String role = "ROLE_USER";
}
