package com.coffee.anomaly.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Entity mapping discoveries of specific anomalous liquids by users.
 * Acts as a join table linking Users and Liquids with discovery metadata.
 */
@Entity
@Table(name = "discoveries", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "liquid_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Discovery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The user who made the discovery
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    // The liquid that was discovered
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "liquid_id", nullable = false)
    private Liquid liquid;

    // Timestamp when the substance was first poured by the user
    @Column(name = "discovered_at", nullable = false)
    private LocalDateTime discoveredAt;
}
