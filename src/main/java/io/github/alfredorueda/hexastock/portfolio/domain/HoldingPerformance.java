package io.github.alfredorueda.hexastock.portfolio.domain;

import java.math.BigDecimal;

/**
 * The performance of one stock in a portfolio, as computed by
 * {@link HoldingPerformanceCalculator}.
 *
 * <p>A value object of the domain. The application layer turns it into the JSON
 * response of {@code GET /api/portfolios/{id}/holdings}.</p>
 */
public record HoldingPerformance(
        String ticker,
        BigDecimal quantity,
        BigDecimal remaining,
        BigDecimal averagePurchasePrice,
        BigDecimal currentPrice,
        BigDecimal unrealizedGain,
        BigDecimal realizedGain
) {}
