package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.portfolio.domain.HoldingPerformance;

import java.math.BigDecimal;

/**
 * One element of {@code GET /api/portfolios/{id}/holdings}: the performance of one stock.
 *
 * @param quantity             shares ever bought
 * @param remaining            shares still owned
 * @param averagePurchasePrice average price of all purchases
 * @param currentPrice         market price now
 * @param unrealizedGain       gain on the shares still owned, at the current price
 * @param realizedGain         profit of all the sales so far
 */
public record HoldingPerformanceResponse(
        String ticker,
        BigDecimal quantity,
        BigDecimal remaining,
        BigDecimal averagePurchasePrice,
        BigDecimal currentPrice,
        BigDecimal unrealizedGain,
        BigDecimal realizedGain
) {
    static HoldingPerformanceResponse from(HoldingPerformance performance) {
        return new HoldingPerformanceResponse(
                performance.ticker(),
                performance.quantity(),
                performance.remaining(),
                performance.averagePurchasePrice(),
                performance.currentPrice(),
                performance.unrealizedGain(),
                performance.realizedGain());
    }
}
