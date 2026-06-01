package com.coffee.anomaly.controller;

import com.coffee.anomaly.entity.User;
import com.coffee.anomaly.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private HttpServletRequest request;

    @InjectMocks
    private AuthController authController;

    @BeforeEach
    void setUp() {
        lenient().when(passwordEncoder.encode(anyString())).thenReturn("hashedPassword");
    }

    @Test
    void register_Success() {
        when(userRepository.findByUsername("newuser")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, String> body = Map.of("username", "newuser", "password", "password123");
        ResponseEntity<?> response = authController.register(body, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertEquals("newuser", responseBody.get("username"));

        verify(userRepository).save(argThat(user -> 
            user.getUsername().equals("newuser") && 
            user.getRole().equals("ROLE_USER")
        ));
    }

    @Test
    void register_UsernameTooShort() {
        Map<String, String> body = Map.of("username", "a", "password", "password123");
        ResponseEntity<?> response = authController.register(body, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertTrue(responseBody.get("error").toString().contains("at least 2 characters"));

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_PasswordTooShort() {
        Map<String, String> body = Map.of("username", "newuser", "password", "123");
        ResponseEntity<?> response = authController.register(body, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertTrue(responseBody.get("error").toString().contains("at least 4 characters"));

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_UsernameBlank() {
        Map<String, String> body = Map.of("username", "   ", "password", "password123");
        ResponseEntity<?> response = authController.register(body, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_DuplicateUsername() {
        User existingUser = User.builder()
                .username("existinguser")
                .password("hashedpass")
                .role("ROLE_USER")
                .build();
        when(userRepository.findByUsername("existinguser")).thenReturn(Optional.of(existingUser));

        Map<String, String> body = Map.of("username", "existinguser", "password", "password123");
        ResponseEntity<?> response = authController.register(body, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertTrue(responseBody.get("error").toString().contains("already exists"));

        verify(userRepository, never()).save(any());
    }

    @Test
    void login_Success() throws Exception {
        User user = User.builder()
                .username("testuser")
                .password("hashedPassword")
                .role("ROLE_USER")
                .build();
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashedPassword")).thenReturn(true);
        doNothing().when(request).login(anyString(), anyString());

        Map<String, String> body = Map.of("username", "testuser", "password", "password123");
        ResponseEntity<?> response = authController.login(body, request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertEquals("testuser", responseBody.get("username"));

        verify(request).login("testuser", "password123");
    }

    @Test
    void login_WrongPassword() throws Exception {
        User user = User.builder()
                .username("testuser")
                .password("hashedPassword")
                .role("ROLE_USER")
                .build();
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongpass", "hashedPassword")).thenReturn(false);

        Map<String, String> body = Map.of("username", "testuser", "password", "wrongpass");
        ResponseEntity<?> response = authController.login(body, request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertTrue(responseBody.get("error").toString().contains("Invalid"));

        verify(request, never()).login(anyString(), anyString());
    }

    @Test
    void login_UserNotFound() throws Exception {
        when(userRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        Map<String, String> body = Map.of("username", "nonexistent", "password", "password123");
        ResponseEntity<?> response = authController.login(body, request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verify(request, never()).login(anyString(), anyString());
    }

    @Test
    void login_MissingUsername() {
        Map<String, String> body = Map.of("password", "password123");
        ResponseEntity<?> response = authController.login(body, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        Map<?, ?> responseBody = (Map<?, ?>) response.getBody();
        assertTrue(responseBody.get("error").toString().contains("required"));
    }

    @Test
    void login_MissingPassword() {
        Map<String, String> body = Map.of("username", "testuser");
        ResponseEntity<?> response = authController.login(body, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    void register_AutoLoginCalled() throws Exception {
        when(userRepository.findByUsername("newuser")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doNothing().when(request).login(anyString(), anyString());

        Map<String, String> body = Map.of("username", "newuser", "password", "password123");
        authController.register(body, request);

        verify(request).login("newuser", "password123");
    }
}
