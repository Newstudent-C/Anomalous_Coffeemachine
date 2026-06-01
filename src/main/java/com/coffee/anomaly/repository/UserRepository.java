package com.coffee.anomaly.repository;

import com.coffee.anomaly.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * Data access repository for managing User entities.
 */
public interface UserRepository extends JpaRepository<User, Long> {

    // Resolves a user account by their unique username
    Optional<User> findByUsername(String username);
}
