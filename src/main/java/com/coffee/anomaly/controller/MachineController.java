package com.coffee.anomaly.controller;

import com.coffee.anomaly.entity.Discovery;
import com.coffee.anomaly.entity.Liquid;
import com.coffee.anomaly.entity.User;
import com.coffee.anomaly.repository.DiscoveryRepository;
import com.coffee.anomaly.repository.LiquidRepository;
import com.coffee.anomaly.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller managing the main anomalous coffee machine interactions:
 * - Querying undiscovered liquids.
 * - Processing a drink request ("pour") and managing user discoveries.
 * - Assessing and unlocking game achievements.
 */
@RestController
@RequestMapping("/api/machine")
@RequiredArgsConstructor
public class MachineController {

    private final LiquidRepository liquidRepository;
    private final DiscoveryRepository discoveryRepository;
    private final UserRepository userRepository;

    // Supported categories of substances in the system
    private static final List<String> ALL_CATEGORIES = List.of(
            "Напої", "Їжа", "Природні рідини", "Рідини тіла", "Хімічні речовини"
    );

    /**
     * Returns a list of liquids that the current user has NOT yet discovered.
     * Used by the client to populate hints for missing substances.
     */
    @GetMapping("/liquids")
    public ResponseEntity<?> getLiquids() {
        String username = getCurrentUsername();
        List<Long> discoveredIds = Collections.emptyList();
        if (username != null && !"anonymousUser".equals(username)) {
            User user = userRepository.findByUsername(username).orElse(null);
            if (user != null) {
                discoveredIds = discoveryRepository.findByUserOrderByDiscoveredAtDesc(user)
                        .stream()
                        .map(d -> d.getLiquid().getId())
                        .collect(Collectors.toList());
            }
        }
        final List<Long> finalDiscoveredIds = discoveredIds;
        List<Map<String, Object>> result = liquidRepository.findAll().stream()
                .filter(l -> !finalDiscoveredIds.contains(l.getId()))
                .map(l -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", l.getId());
                    m.put("category", l.getCategory());
                    m.put("hint", l.getHint());
                    return m;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    /**
     * Pours a liquid based on a user-submitted name or alias.
     * Records new discoveries, increments progress, and triggers achievements.
     */
    @PostMapping("/pour")
    @Transactional
    public ResponseEntity<?> pour(@RequestBody Map<String, Object> body) {
        String username = getCurrentUsername();
        if (username == null || "anonymousUser".equals(username)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Unauthorized"));
        }
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User not found"));
        }

        Object nameObj = body.get("name");
        if (nameObj == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Name is required"));
        }

        String name = nameObj.toString().trim();
        if (name.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Name cannot be empty"));
        }
        if (name.length() > 100) {
            return ResponseEntity.badRequest().body(Map.of("error", "Name too long"));
        }

        // Try exact name search first
        Liquid liquid = liquidRepository.findByNameIgnoreCase(name).orElse(null);

        // If not found, try searching aliases (comma-separated list in DB)
        if (liquid == null && !name.contains("|")) {
            List<Liquid> matches = liquidRepository.searchByAlias(name);
            if (!matches.isEmpty()) {
                liquid = matches.get(0);
            }
        }

        // If still not found, return 404 error
        if (liquid == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Unknown liquid. No such drink exists in this dimension."));
        }

        // Check if the user has already discovered this specific liquid
        boolean alreadyDiscovered = discoveryRepository.existsByUserAndLiquid(user, liquid);

        // If it's a new discovery, save it to the database
        if (!alreadyDiscovered) {
            Discovery discovery = Discovery.builder()
                    .user(user)
                    .liquid(liquid)
                    .discoveredAt(LocalDateTime.now())
                    .build();
            discoveryRepository.save(discovery);
            discoveryRepository.flush();
        }

        long totalDiscovered = discoveryRepository.countByUser(user);
        Map<String, Long> categoryCounts = getCategoryCounts(user);

        // Check if this new discovery triggers any achievements
        List<String> newAchievements = alreadyDiscovered
                ? Collections.emptyList()
                : checkAchievements(totalDiscovered, categoryCounts);

        Map<String, Object> response = new HashMap<>();
        response.put("name", liquid.getName());
        response.put("category", liquid.getCategory());
        response.put("fact", liquid.getFact());
        response.put("alreadyKnown", alreadyDiscovered);
        response.put("newAchievements", newAchievements);
        return ResponseEntity.ok(response);
    }

    /**
     * Helper to group discovery counts by liquid category.
     */
    private Map<String, Long> getCategoryCounts(User user) {
        List<Object[]> rows = discoveryRepository.countByUserGroupedByCategory(user);
        Map<String, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((String) row[0], (Long) row[1]);
        }
        return map;
    }

    /**
     * Triggers milestone achievements based on totals and category completions.
     */
    private List<String> checkAchievements(long total, Map<String, Long> catCounts) {
        List<String> achievements = new ArrayList<>();

        // Total milestone achievements
        if (total == 1) achievements.add("Перший ковток");
        if (total == 10) achievements.add("Дегустатор");
        if (total == 25) achievements.add("Знавець");
        if (total == 50) achievements.add("Майстер-аномалій");
        if (total == 100) achievements.add("Майстер-100");

        // Category completion achievements (20 substances of each)
        if (catCounts.getOrDefault("Напої", 0L) == 20) achievements.add("Кавоман");
        if (catCounts.getOrDefault("Їжа", 0L) == 20) achievements.add("Гурман");
        if (catCounts.getOrDefault("Природні рідини", 0L) == 20) achievements.add("Натураліст");
        if (catCounts.getOrDefault("Рідини тіла", 0L) == 20) achievements.add("Біолог");
        if (catCounts.getOrDefault("Хімічні речовини", 0L) == 20) achievements.add("Алхімік");

        return achievements;
    }

    /**
     * Helper to retrieve the current user username from Spring Security context.
     */
    private String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || "anonymousUser".equals(auth.getName())) return null;
        return auth.getName();
    }
}
