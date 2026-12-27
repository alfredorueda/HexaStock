package io.github.alfredorueda.hexastock.marketdata.application;

import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;

import java.time.Instant;

/**
 * JSON body of {@code GET /api/stocks/{symbol}}.
 *
 * <p>The API shows a price as a plain number and always in USD (the application has a
 * single currency).</p>
 */
public record StockPriceResponse(
        String symbol, double price, Instant time, String currency
) {

    public static StockPriceResponse from(StockPrice stockPrice) {
        return new StockPriceResponse(
            stockPrice.ticker().value(),
            stockPrice.price().value().doubleValue(),
            stockPrice.time(),
            "USD"  // Single-currency assumption
        );
    }
}
