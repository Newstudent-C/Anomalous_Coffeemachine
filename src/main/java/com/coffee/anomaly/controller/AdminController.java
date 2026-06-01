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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Controller providing administrative statistics, reports, and CRUD operations.
 * Secured via Spring Security to only allow authenticated administrator accounts.
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserRepository userRepository;
    private final DiscoveryRepository discoveryRepository;
    private final LiquidRepository liquidRepository;

    // ===== DASHBOARD STATS =====

    /**
     * Retrieves overall user metrics and list of users sorted by discovery counts.
     */
    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        long totalUsers = userRepository.count();
        long totalLiquids = liquidRepository.count();

        List<Map<String, Object>> userList = userRepository.findAll().stream()
                .map(u -> {
                    long count = discoveryRepository.countByUser(u);
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", u.getId());
                    m.put("username", u.getUsername());
                    m.put("role", u.getRole());
                    m.put("discoveries", count);
                    return m;
                })
                .sorted((a, b) -> Long.compare((Long) b.get("discoveries"), (Long) a.get("discoveries")))
                .collect(Collectors.toList());

        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", totalUsers);
        stats.put("totalLiquids", totalLiquids);
        stats.put("users", userList);
        return ResponseEntity.ok(stats);
    }

    /**
     * Aggregates discoveries by category type (e.g. nature, chemical, food).
     */
    @GetMapping("/category-stats")
    public ResponseEntity<?> getCategoryStats() {
        List<Object[]> rows = discoveryRepository.countAllGroupedByCategory();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> m = new HashMap<>();
            m.put("category", row[0]);
            m.put("count", row[1]);
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    // ===== USER MANAGEMENT =====

    /**
     * Deletes a user and all their discoveries from the database.
     * Prevents deletion of the admin's own account.
     */
    @DeleteMapping("/users/{id}")
    @Transactional
    public ResponseEntity<?> deleteUser(@PathVariable Long id) {
        Optional<User> opt = userRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "User not found"));
        }
        User user = opt.get();
        // Prevent admin from deleting their own account
        if ("ROLE_ADMIN".equals(user.getRole())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Cannot delete admin accounts"));
        }
        discoveryRepository.deleteByUser(user);
        userRepository.delete(user);
        return ResponseEntity.ok(Map.of("message", "User deleted"));
    }

    /**
     * Lists all discoveries made by a specific user.
     */
    @GetMapping("/users/{id}/discoveries")
    public ResponseEntity<?> getUserDiscoveries(@PathVariable Long id) {
        Optional<User> opt = userRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "User not found"));
        }
        User user = opt.get();
        List<Map<String, Object>> result = discoveryRepository.findByUserOrderByDiscoveredAtDesc(user)
                .stream()
                .map(d -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", d.getId());
                    m.put("liquidName", d.getLiquid().getName());
                    m.put("category", d.getLiquid().getCategory());
                    m.put("discoveredAt", d.getDiscoveredAt().toString());
                    return m;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    // ===== DISCOVERY MANAGEMENT =====

    /**
     * Deletes a specific discovery record by its ID.
     */
    @DeleteMapping("/discoveries/{id}")
    @Transactional
    public ResponseEntity<?> deleteDiscovery(@PathVariable Long id) {
        if (!discoveryRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Discovery not found"));
        }
        discoveryRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Discovery deleted"));
    }

    // ===== LIQUID MANAGEMENT =====

    /**
     * Returns the full list of all liquids in the database.
     */
    @GetMapping("/liquids")
    public ResponseEntity<?> getAllLiquids() {
        List<Map<String, Object>> result = liquidRepository.findAll().stream()
                .map(l -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", l.getId());
                    m.put("code", l.getCode());
                    m.put("name", l.getName());
                    m.put("category", l.getCategory());
                    m.put("fact", l.getFact());
                    m.put("hint", l.getHint());
                    m.put("aliases", l.getAliases());
                    return m;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    /**
     * Creates a new liquid substance in the database.
     */
    @PostMapping("/liquids")
    public ResponseEntity<?> createLiquid(@RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String category = (String) body.get("category");
        String fact = (String) body.get("fact");
        String hint = (String) body.get("hint");
        String aliases = (String) body.get("aliases");
        Object codeObj = body.get("code");

        if (name == null || name.isBlank() || category == null || category.isBlank()
                || fact == null || fact.isBlank() || hint == null || hint.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Fields name, category, fact, hint are required"));
        }

        int code = codeObj != null ? ((Number) codeObj).intValue() : generateNextCode();

        Liquid liquid = Liquid.builder()
                .code(code)
                .name(name.trim())
                .category(category.trim())
                .fact(fact.trim())
                .hint(hint.trim())
                .aliases(aliases != null ? aliases.trim() : "")
                .build();
        liquidRepository.save(liquid);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", liquid.getId());
        result.put("code", liquid.getCode());
        result.put("name", liquid.getName());
        return ResponseEntity.ok(result);
    }

    /**
     * Updates an existing liquid substance by ID.
     */
    @PutMapping("/liquids/{id}")
    public ResponseEntity<?> updateLiquid(@PathVariable Long id,
                                          @RequestBody Map<String, Object> body) {
        Optional<Liquid> opt = liquidRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Liquid not found"));
        }
        Liquid liquid = opt.get();

        if (body.containsKey("name")) liquid.setName(((String) body.get("name")).trim());
        if (body.containsKey("category")) liquid.setCategory(((String) body.get("category")).trim());
        if (body.containsKey("fact")) liquid.setFact(((String) body.get("fact")).trim());
        if (body.containsKey("hint")) liquid.setHint(((String) body.get("hint")).trim());
        if (body.containsKey("aliases")) liquid.setAliases(((String) body.get("aliases")).trim());
        if (body.containsKey("code")) liquid.setCode(((Number) body.get("code")).intValue());

        liquidRepository.save(liquid);
        return ResponseEntity.ok(Map.of("message", "Liquid updated"));
    }

    /**
     * Deletes a liquid and all associated discovery records.
     */
    @DeleteMapping("/liquids/{id}")
    @Transactional
    public ResponseEntity<?> deleteLiquid(@PathVariable Long id) {
        Optional<Liquid> opt = liquidRepository.findById(id);
        if (opt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Liquid not found"));
        }
        Liquid liquid = opt.get();
        discoveryRepository.deleteByLiquid(liquid);
        liquidRepository.delete(liquid);
        return ResponseEntity.ok(Map.of("message", "Liquid deleted"));
    }

    /**
     * Generates the next available numeric code for a new liquid.
     */
    private int generateNextCode() {
        return liquidRepository.findAll().stream()
                .mapToInt(Liquid::getCode)
                .max()
                .orElse(0) + 1;
    }
}
