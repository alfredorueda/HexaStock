package io.github.alfredorueda.hexastock.portfolio.web;

import java.math.BigDecimal;

/**
 * JSON body of {@code POST /api/portfolios/{id}/withdrawals}: {@code {"amount": 500}}.
 */
public record WithdrawalRequest(BigDecimal amount) {
}
