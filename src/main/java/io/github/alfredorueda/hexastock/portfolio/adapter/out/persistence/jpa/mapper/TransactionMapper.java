package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.mapper;

import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.entity.TransactionJpaEntity;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.DepositTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.PurchaseTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.SaleTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.TransactionId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.WithdrawalTransaction;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;

public final class TransactionMapper {

    private TransactionMapper() {
        // Utility class - prevent instantiation
    }

    public static Transaction toModelEntity(TransactionJpaEntity e) {
        return switch (e.getType()) {
            case DEPOSIT -> new DepositTransaction(
                    TransactionId.of(e.getId()),
                    PortfolioId.of(e.getPortfolioId()),
                    Money.of(e.getTotalAmount()),
                    e.getCreatedAt());

            case WITHDRAWAL -> new WithdrawalTransaction(
                    TransactionId.of(e.getId()),
                    PortfolioId.of(e.getPortfolioId()),
                    Money.of(e.getTotalAmount()),
                    e.getCreatedAt());

            case PURCHASE -> new PurchaseTransaction(
                    TransactionId.of(e.getId()),
                    PortfolioId.of(e.getPortfolioId()),
                    Ticker.of(e.getTicker()),
                    ShareQuantity.of(e.getQuantity()),
                    Price.of(e.getUnitPrice()),
                    Money.of(e.getTotalAmount()),
                    e.getCreatedAt());

            case SALE -> new SaleTransaction(
                    TransactionId.of(e.getId()),
                    PortfolioId.of(e.getPortfolioId()),
                    Ticker.of(e.getTicker()),
                    ShareQuantity.of(e.getQuantity()),
                    Price.of(e.getUnitPrice()),
                    Money.of(e.getTotalAmount()),
                    Money.of(e.getProfit()),
                    e.getCreatedAt());
        };
    }

    public static TransactionJpaEntity toJpaEntity(Transaction tx) {
        return TransactionJpaEntity.builder()
                .id(tx.id().value())
                .portfolioId(tx.portfolioId().value())
                .type(tx.type())
                .ticker(tx.ticker() != null ? tx.ticker().value() : null)
                .quantity(tx.quantity().value())
                .unitPrice(tx.unitPrice() != null ? tx.unitPrice().value() : null)
                .totalAmount(tx.totalAmount().amount())
                .profit(tx.profit().amount())
                .createdAt(tx.createdAt())
                .build();
    }
}