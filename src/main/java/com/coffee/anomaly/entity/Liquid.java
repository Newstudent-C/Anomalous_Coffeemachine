package com.coffee.anomaly.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Entity mapping a single substance (liquid) available in the coffee machine.
 * Stores identity details, categories, descriptions/facts, hints, and alternative names.
 */
@Entity
@Table(name = "liquids")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Liquid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Unique numeric code for the substance
    @Column(unique = true, nullable = false)
    private Integer code;

    // Main name of the substance (e.g. "Americano")
    @Column(nullable = false)
    private String name;

    // Category type (e.g. food, nature, body)
    @Column(nullable = false)
    private String category;

    // Interesting fact shown to the user upon discovering the liquid
    @Column(nullable = false, columnDefinition = "TEXT")
    private String fact;

    // A hint shown in the almanac to guide the user in discovering this liquid
    @Column(nullable = false, columnDefinition = "TEXT")
    private String hint;

    // Comma-separated list of synonyms or typo variations
    @Column(columnDefinition = "TEXT")
    private String aliases;
}
