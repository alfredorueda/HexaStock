package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;

public record PortfolioResponseDTO(
    String id,
    String name,
    BigDecimal balance,
    LocalDateTime createdAt
) {
    public static PortfolioResponseDTO from(Portfolio p) {
        return new PortfolioResponseDTO(
            p.getId().value(),
            p.getName(),
            p.getBalance().amount(),
            p.getCreatedAt()
        );
    }
}
