package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * JSON body of {@code GET /api/portfolios/{id}}, and of each element of
 * {@code GET /api/portfolios}.
 */
public record PortfolioResponse(
    String id,
    String ownerName,
    BigDecimal balance,
    LocalDateTime createdAt
) {
    static PortfolioResponse from(Portfolio portfolio) {
        return new PortfolioResponse(
            portfolio.getId(),
            portfolio.getOwnerName(),
            portfolio.getBalance().amount(),
            portfolio.getCreatedAt()
        );
    }
}
