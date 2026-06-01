package com.coffee.anomaly.repository;

import com.coffee.anomaly.entity.Liquid;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Data access repository for managing Liquid entities (substances).
 */
public interface LiquidRepository extends JpaRepository<Liquid, Long> {

    // Look up a liquid by its unique numeric code
    Optional<Liquid> findByCode(Integer code);

    // Case-insensitive exact name match (e.g. searching "water")
    Optional<Liquid> findByNameIgnoreCase(String name);

    // Searches aliases column (which is a pipe-delimited list of terms in DB) using exact token matches
    @Query("SELECT l FROM Liquid l WHERE LOWER(CONCAT('|', l.aliases, '|')) LIKE LOWER(CONCAT('%|', :token, '|%'))")
    List<Liquid> searchByAlias(@Param("token") String token);
}
