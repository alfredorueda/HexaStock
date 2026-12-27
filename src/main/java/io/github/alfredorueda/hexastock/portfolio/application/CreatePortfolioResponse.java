package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;

import java.math.BigDecimal;

/**
 * JSON body of {@code POST /api/portfolios} (201 Created).
 *
 * @param id          the generated portfolio id
 * @param ownerName   the name of the owner
 * @param cashBalance the cash balance, always 0.00 for a new portfolio
 * @param currency    always "USD" (the application has a single currency)
 */
public record CreatePortfolioResponse(
    String id,
    String ownerName,
    BigDecimal cashBalance,
    String currency
) {
    static CreatePortfolioResponse from(Portfolio portfolio) {
        return new CreatePortfolioResponse(
            portfolio.getId(),
            portfolio.getOwnerName(),
            portfolio.getBalance().amount(),
            "USD" // Fixed currency for the single-currency teaching model
        );
    }
}
