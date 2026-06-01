package com.coffee.anomaly.controller;

import com.coffee.anomaly.entity.Discovery;
import com.coffee.anomaly.entity.User;
import com.coffee.anomaly.repository.DiscoveryRepository;
import com.coffee.anomaly.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller handling user-specific queries, such as the list of discovered liquids
 * (inventory) and status of unlocked/locked achievements.
 */
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final DiscoveryRepository discoveryRepository;
    private final UserRepository userRepository;

    // Static registry of all achievements, their description and threshold criteria
    private static final List<AchievementDef> ALL_ACHIEVEMENTS = List.of(
            new AchievementDef("Перший ковток", "Відкрийте першу рідину", 1),
            new AchievementDef("Дегустатор", "Відкрийте 10 рідин", 10),
            new AchievementDef("Знавець", "Відкрийте 25 рідин", 25),
            new AchievementDef("Майстер-аномалій", "Відкрийте 50 рідин", 50),
            new AchievementDef("Майстер-100", "Відкрийте всі 100 рідин", 100),
            new AchievementDef("Кавоман", "Відкрийте всі Напої", 20),
            new AchievementDef("Гурман", "Відкрийте всю Їжу", 20),
            new AchievementDef("Натураліст", "Відкрийте всі Природні рідини", 20),
            new AchievementDef("Біолог", "Відкрийте всі Рідини тіла", 20),
            new AchievementDef("Алхімік", "Відкрийте всі Хімічні речовини", 20)
    );

    // Map linking category names to their completion achievement name
    private static final Map<String, String> CATEGORY_ACHIEVEMENT = Map.of(
            "Напої", "Кавоман",
            "Їжа", "Гурман",
            "Природні рідини", "Натураліст",
            "Рідини тіла", "Біолог",
            "Хімічні речовини", "Алхімік"
    );

    /**
     * Retrieves the history of all liquids discovered by the current user.
     */
    @GetMapping("/me/inventory")
    public ResponseEntity<?> getMyInventory() {
        String username = getCurrentUsername();
        if (username == null || "anonymousUser".equals(username)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized"));
        }
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "User not found"));
        }

        List<Discovery> discoveries = discoveryRepository.findByUserOrderByDiscoveredAtDesc(user);

        List<Map<String, Object>> inventory = discoveries.stream()
                .map(d -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("name", d.getLiquid().getName());
                    m.put("category", d.getLiquid().getCategory());
                    m.put("fact", d.getLiquid().getFact());
                    m.put("discoveredAt", d.getDiscoveredAt().toString());
                    return m;
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(inventory);
    }

    /**
     * Processes and returns status for all achievements (unlocked/locked) for the user.
     */
    @GetMapping("/me/achievements")
    public ResponseEntity<?> getMyAchievements() {
        String username = getCurrentUsername();
        if (username == null || "anonymousUser".equals(username)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized"));
        }
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "User not found"));
        }

        long total = discoveryRepository.countByUser(user);
        List<Object[]> catRows = discoveryRepository.countByUserGroupedByCategory(user);
        Map<String, Long> catCounts = new HashMap<>();
        for (Object[] row : catRows) {
            catCounts.put((String) row[0], (Long) row[1]);
        }

        // Evaluate unlocked state for each achievement rules
        Set<String> unlocked = new HashSet<>();
        if (total >= 1) unlocked.add("Перший ковток");
        if (total >= 10) unlocked.add("Дегустатор");
        if (total >= 25) unlocked.add("Знавець");
        if (total >= 50) unlocked.add("Майстер-аномалій");
        if (total >= 100) unlocked.add("Майстер-100");
        for (Map.Entry<String, String> entry : CATEGORY_ACHIEVEMENT.entrySet()) {
            if (catCounts.getOrDefault(entry.getKey(), 0L) >= 20) {
                unlocked.add(entry.getValue());
            }
        }

        // Map definitions to response model
        List<Map<String, Object>> result = new ArrayList<>();
        for (AchievementDef def : ALL_ACHIEVEMENTS) {
            Map<String, Object> m = new HashMap<>();
            m.put("name", def.name);
            m.put("description", def.description);
            m.put("unlocked", unlocked.contains(def.name));
            result.add(m);
        }

        return ResponseEntity.ok(result);
    }

    /**
     * Resolves the current session user username.
     */
    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || "anonymousUser".equals(auth.getName())) return null;
        return auth.getName();
    }

    // Helper representation for local static registry
    private record AchievementDef(String name, String description, int threshold) {}
}
