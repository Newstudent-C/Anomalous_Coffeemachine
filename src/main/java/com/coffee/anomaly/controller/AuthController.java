package com.coffee.anomaly.controller;

import com.coffee.anomaly.entity.User;
import com.coffee.anomaly.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controller managing user authentication operations including registration and login.
 * Integrates directly with the Servlet API to establish security sessions.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    /**
     * Registers a new user account, encodes their password, and attempts auto-login.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body,
                                      HttpServletRequest request) {
        String username = body.get("username");
        String password = body.get("password");

        // Basic registration payload validations
        if (username == null || username.isBlank() || username.length() < 2) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username must be at least 2 characters"));
        }
        if (password == null || password.isBlank() || password.length() < 4) {
            return ResponseEntity.badRequest().body(Map.of("error", "Password must be at least 4 characters"));
        }
        if (userRepository.findByUsername(username).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "Username already exists"));
        }

        // Build and save user with Bcrypt-encoded password
        User user = User.builder()
                .username(username)
                .password(passwordEncoder.encode(password))
                .role("ROLE_USER")
                .build();
        userRepository.save(user);

        // Attempt automatic login after registration
        try {
            request.login(username, password);
        } catch (Exception e) {
            // Registration succeeded but auto-login failed — user can login manually
        }

        return ResponseEntity.ok(Map.of("username", username));
    }

    /**
     * Validates credentials and logs the user in, establishing a session.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body,
                                   HttpServletRequest request) {
        String username = body.get("username");
        String password = body.get("password");

        if (username == null || password == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Username and password are required"));
        }

        var userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty() || !passwordEncoder.matches(password, userOpt.get().getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Invalid username or password"));
        }

        // Invoke Servlet container level login to associate user principal and create JSESSIONID
        try {
            request.login(username, password);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication failed"));
        }

        return ResponseEntity.ok(Map.of("username", username));
    }
}
