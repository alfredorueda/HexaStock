package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.portfolio.domain.Transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One element of {@code GET /api/portfolios/{id}/transactions}.
 *
 * <p>The same flat shape for every kind of transaction: {@code ticker} and
 * {@code unitPrice} are {@code null} for deposits and withdrawals, {@code quantity} is 0
 * for them, and {@code profit} is 0.00 except for sales.</p>
 */
public record TransactionResponse(
        String id,
        String portfolioId,
        String type,
        String ticker,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount,
        BigDecimal profit,
        LocalDateTime createdAt
) {
    static TransactionResponse from(Transaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getPortfolioId(),
                tx.getType().name(),
                tx.getTicker() != null ? tx.getTicker().value() : null,
                tx.getQuantity().value(),
                tx.getUnitPrice() != null ? tx.getUnitPrice().value() : null,
                tx.getTotalAmount().amount(),
                tx.getProfit().amount(),
                tx.getCreatedAt()
        );
    }
}
