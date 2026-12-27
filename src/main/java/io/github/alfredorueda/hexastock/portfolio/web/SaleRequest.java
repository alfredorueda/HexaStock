package io.github.alfredorueda.hexastock.portfolio.web;

/**
 * JSON body of {@code POST /api/portfolios/{id}/sales}:
 * {@code {"ticker": "AAPL", "quantity": 5}}.
 *
 * <p>There is no price: the service sells at the current market price.</p>
 */
public record SaleRequest(String ticker, int quantity) {
}
