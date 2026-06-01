package com.coffee.anomaly;

import com.coffee.anomaly.entity.Liquid;
import com.coffee.anomaly.entity.User;
import com.coffee.anomaly.repository.LiquidRepository;
import com.coffee.anomaly.repository.UserRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * DataInitializer runs on application startup to seed the database
 * with baseline substances (liquids) and a default admin user.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final LiquidRepository liquidRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public void run(String... args) {
        // 1. Seed liquids if database is empty
        if (liquidRepository.count() > 0) {
            log.info("Database already populated, skipping initialization");
        } else {
            try {
                // Read base substances from JSON file in classpath
                ClassPathResource resource = new ClassPathResource("data/substances_db.json");
                InputStream is = resource.getInputStream();
                List<Map<String, Object>> items = objectMapper.readValue(is, new TypeReference<>() {});

                List<Liquid> liquids = new ArrayList<>();
                for (Map<String, Object> item : items) {
                    Liquid liquid = Liquid.builder()
                            .code(toInt(item.get("code")))
                            .name((String) item.get("name"))
                            .category((String) item.get("category"))
                            .fact((String) item.get("fact"))
                            .hint((String) item.get("hint"))
                            .aliases((String) item.get("aliases"))
                            .build();
                    liquids.add(liquid);
                }
                liquidRepository.saveAll(liquids);
                log.info("Loaded {} substances into database", liquids.size());
            } catch (Exception e) {
                log.error("Failed to load substances database", e);
            }
        }

        // 2. Create a default admin user if none exists
        if (userRepository.count() == 0) {
            User admin = User.builder()
                    .username("admin")
                    .password(passwordEncoder.encode("admin123"))
                    .role("ROLE_ADMIN")
                    .build();
            userRepository.save(admin);
            log.info("Created admin user (username: admin, password: admin123)");
        }
    }

    /**
     * Safely converts generic object values into integers for database codes.
     */
    private int toInt(Object val) {
        if (val instanceof Number) return ((Number) val).intValue();
        if (val instanceof String) return Integer.parseInt((String) val);
        return 0;
    }
}
