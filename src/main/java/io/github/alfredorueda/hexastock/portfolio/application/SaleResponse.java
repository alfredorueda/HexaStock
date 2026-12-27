package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.portfolio.domain.SellResult;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

import java.math.BigDecimal;

/**
 * JSON body of {@code POST /api/portfolios/{id}/sales}: what was sold and its financial
 * result.
 *
 * @param proceeds  money received: quantity × sale price
 * @param costBasis what the sold shares cost when bought (FIFO)
 * @param profit    proceeds − cost basis; negative for a loss
 */
public record SaleResponse(
    String portfolioId,
    String ticker,
    int quantity,
    BigDecimal proceeds,
    BigDecimal costBasis,
    BigDecimal profit
) {
    static SaleResponse from(String portfolioId, Ticker ticker, ShareQuantity quantity, SellResult result) {
        return new SaleResponse(
            portfolioId,
            ticker.value(),
            quantity.value(),
            result.proceeds().amount(),
            result.costBasis().amount(),
            result.profit().amount()
        );
    }
}
