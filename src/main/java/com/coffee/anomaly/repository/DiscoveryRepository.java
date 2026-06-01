package com.coffee.anomaly.repository;

import com.coffee.anomaly.entity.Discovery;
import com.coffee.anomaly.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Data access repository for managing Discovery entities.
 * Includes helpers for checking discovery progress and aggregating counts by category.
 */
public interface DiscoveryRepository extends JpaRepository<Discovery, Long> {

    // Retrieve discoveries by User sorted newest first
    List<Discovery> findByUserOrderByDiscoveredAtDesc(User user);

    // Check if user has discovered a specific liquid
    boolean existsByUserAndLiquid(User user, com.coffee.anomaly.entity.Liquid liquid);

    // Count total discoveries made by a single user
    long countByUser(User user);

    // Groups user discoveries by liquid categories for achievement evaluations
    @Query("SELECT d.liquid.category, COUNT(d) FROM Discovery d WHERE d.user = :user GROUP BY d.liquid.category")
    List<Object[]> countByUserGroupedByCategory(@Param("user") User user);

    // Groups all user discoveries globally by category for admin dashboard reports
    @Query("SELECT d.liquid.category, COUNT(d) FROM Discovery d GROUP BY d.liquid.category")
    List<Object[]> countAllGroupedByCategory();

    // Retrieve all discoveries for a user (without ordering)
    List<Discovery> findByUser(User user);

    // Cascade delete all discoveries belonging to a user
    void deleteByUser(User user);

    // Cascade delete all discoveries linked to a specific liquid
    void deleteByLiquid(com.coffee.anomaly.entity.Liquid liquid);
}
