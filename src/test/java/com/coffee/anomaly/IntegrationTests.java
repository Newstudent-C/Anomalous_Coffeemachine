package com.coffee.anomaly;

import com.coffee.anomaly.entity.User;
import com.coffee.anomaly.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class IntegrationTests {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private org.springframework.test.web.servlet.MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String json(Object obj) throws Exception {
        return objectMapper.writeValueAsString(obj);
    }

    @BeforeEach
    void setup() {
        if (userRepository.findByUsername("testuser").isEmpty()) {
            User u = User.builder()
                    .username("testuser")
                    .password(passwordEncoder.encode("testpass"))
                    .role("ROLE_USER")
                    .build();
            userRepository.save(u);
        }
    }

    @Test
    void registerNewUser() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", "reguser_" + System.nanoTime(), "password", "testpass1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").exists());
    }

    @Test
    void registerDuplicateFails() throws Exception {
        String name = "dup_" + System.nanoTime();
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", name, "password", "pass1"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", name, "password", "pass2"))))
                .andExpect(status().isConflict());
    }

    @Test
    void loginWrongPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("username", "admin", "password", "wrongpass"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void pourKnownSubstance() throws Exception {
        mockMvc.perform(post("/api/machine/pour")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", "Кава")))
                .with(SecurityMockMvcRequestPostProcessors.user("testuser").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Кава"))
                .andExpect(jsonPath("$.alreadyKnown").value(false))
                .andExpect(jsonPath("$.fact").exists())
                .andExpect(jsonPath("$.newAchievements").isArray());
    }

    @Test
    void pourSameSubstanceTwice() throws Exception {
        String uname = "tw_" + System.nanoTime();
        userRepository.save(User.builder().username(uname).password(passwordEncoder.encode("p")).role("ROLE_USER").build());

        mockMvc.perform(post("/api/machine/pour")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", "Кава")))
                .with(SecurityMockMvcRequestPostProcessors.user(uname).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alreadyKnown").value(false));

        mockMvc.perform(post("/api/machine/pour")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", "Кава")))
                .with(SecurityMockMvcRequestPostProcessors.user(uname).roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.alreadyKnown").value(true));
    }

    @Test
    void pourUnknownReturns404() throws Exception {
        mockMvc.perform(post("/api/machine/pour")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("name", "НесіючнаРечовина999")))
                .with(SecurityMockMvcRequestPostProcessors.user("testuser").roles("USER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void inventoryReturnsArray() throws Exception {
        mockMvc.perform(get("/api/user/me/inventory")
                .with(SecurityMockMvcRequestPostProcessors.user("testuser").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void achievementsListHas10() throws Exception {
        mockMvc.perform(get("/api/user/me/achievements")
                .with(SecurityMockMvcRequestPostProcessors.user("testuser").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(10));
    }

    @Test
    void liquidsNoNameLeak() throws Exception {
        var result = mockMvc.perform(get("/api/machine/liquids")
                .with(SecurityMockMvcRequestPostProcessors.user("testuser").roles("USER")))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        List<?> list = objectMapper.readValue(body, List.class);
        assert !list.isEmpty() : "Liquids should not be empty";
        Map<?, ?> first = (Map<?, ?>) list.get(0);
        assert first.containsKey("id") : "Has id";
        assert first.containsKey("category") : "Has category";
        assert first.containsKey("hint") : "Has hint";
        assert !first.containsKey("name") : "No name (anti-cheat)";
    }

    @Test
    void adminStatsRequiresAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/stats")
                .with(SecurityMockMvcRequestPostProcessors.user("testuser").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminStatsSuccess() throws Exception {
        mockMvc.perform(get("/api/admin/stats")
                .with(SecurityMockMvcRequestPostProcessors.user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").exists())
                .andExpect(jsonPath("$.totalLiquids").value(100))
                .andExpect(jsonPath("$.users").isArray());
    }
}
