package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.domain;

import jakarta.persistence.Column;

/**
 * ALLOWED (rules 5 and 8): the domain may use JPA mapping annotations, because the
 * entities are also the database mapping.
 *
 * <p>A real entity would also have {@code @Entity}; it is left out here so that
 * Spring Boot does not pick this example up as an entity of the application.</p>
 */
public class LotWithAColumnMapping {

    @Column(name = "remaining_shares", nullable = false)
    private int remainingShares;
}
