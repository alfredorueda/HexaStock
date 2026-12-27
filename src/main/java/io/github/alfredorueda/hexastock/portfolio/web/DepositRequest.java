package io.github.alfredorueda.hexastock.portfolio.web;

import java.math.BigDecimal;

/**
 * JSON body of {@code POST /api/portfolios/{id}/deposits}: {@code {"amount": 1000}}.
 */
public record DepositRequest(BigDecimal amount) {
}
