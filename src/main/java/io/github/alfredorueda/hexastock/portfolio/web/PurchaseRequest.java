package io.github.alfredorueda.hexastock.portfolio.web;

/**
 * JSON body of {@code POST /api/portfolios/{id}/purchases}:
 * {@code {"ticker": "AAPL", "quantity": 10}}.
 *
 * <p>There is no price: the service buys at the current market price.</p>
 */
public record PurchaseRequest(String ticker, int quantity) {
}
