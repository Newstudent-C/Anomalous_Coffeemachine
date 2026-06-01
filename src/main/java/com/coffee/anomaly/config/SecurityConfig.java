package com.coffee.anomaly.config;

import com.coffee.anomaly.entity.User;
import com.coffee.anomaly.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Map;

/**
 * Security Configuration class that configures Spring Security.
 * Handles request authorization, session management, logout behavior, and authentication logic.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final ObjectMapper objectMapper;

    public SecurityConfig(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Configures the main HTTP security filter chain.
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // Disable Cross-Site Request Forgery checks as we are using REST endpoints
            .csrf(AbstractHttpConfigurer::disable)
            // Disable default form-based login page in favor of custom REST endpoints
            .formLogin(form -> form.disable())
            // Configure custom logout behavior
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((req, res, auth) -> {
                    res.setStatus(HttpServletResponse.SC_OK);
                    res.setContentType("application/json");
                    res.getWriter().write(objectMapper.writeValueAsString(Map.of("message", "Logged out")));
                })
                .deleteCookies("JSESSIONID")
            )
            // Define access control rules for web requests
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll() // Anyone can register or login
                .requestMatchers("/", "/index.html", "/style.css", "/app.js", "/favicon.ico").permitAll() // Public web assets
                .requestMatchers("/*.mp3", "/*.ogg").permitAll() // Public audio assets
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html").permitAll() // OpenAPI doc pages
                .requestMatchers("/admin.html").permitAll() // Admin dashboard HTML (REST endpoints are protected)
                .requestMatchers("/api/admin/**").hasRole("ADMIN") // Require ROLE_ADMIN for admin REST operations
                .requestMatchers("/api/**").authenticated() // Require authentication for general API endpoints
                .anyRequest().permitAll()
            )
            // Configure standard session management (stateful via HTTP sessions)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
            )
            // Customize error handling for security failures
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, authEx) -> {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType("application/json");
                    res.getWriter().write(objectMapper.writeValueAsString(Map.of("error", "Unauthorized")));
                })
                .accessDeniedHandler((req, res, accessEx) -> {
                    res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    res.setContentType("application/json");
                    res.getWriter().write(objectMapper.writeValueAsString(Map.of("error", "Forbidden")));
                })
            );

        return http.build();
    }

    /**
     * Bridges Spring Security with the custom User entity from the database.
     */
    @Bean
    public UserDetailsService userDetailsService(UserRepository userRepository) {
        return username -> {
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));
            return org.springframework.security.core.userdetails.User
                    .withUsername(user.getUsername())
                    .password(user.getPassword())
                    .roles(user.getRole() != null ? user.getRole().replace("ROLE_", "") : "USER")
                    .build();
        };
    }

    /**
     * Creates an AuthenticationManager which delegates check logic to the DaoAuthenticationProvider.
     */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    /**
     * Password encoder bean utilizing BCrypt hashing algorithm.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
