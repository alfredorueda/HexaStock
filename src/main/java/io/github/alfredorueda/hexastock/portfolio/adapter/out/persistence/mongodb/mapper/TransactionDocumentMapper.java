package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.mapper;

import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.document.TransactionDocument;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.DepositTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.PurchaseTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.SaleTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.TransactionId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.WithdrawalTransaction;

public final class TransactionDocumentMapper {

    private TransactionDocumentMapper() {
    }

    public static Transaction toModelEntity(TransactionDocument doc) {
        return switch (doc.type()) {
            case DEPOSIT -> new DepositTransaction(
                    TransactionId.of(doc.id()),
                    PortfolioId.of(doc.portfolioId()),
                    Money.of(doc.totalAmount()),
                    doc.createdAt());

            case WITHDRAWAL -> new WithdrawalTransaction(
                    TransactionId.of(doc.id()),
                    PortfolioId.of(doc.portfolioId()),
                    Money.of(doc.totalAmount()),
                    doc.createdAt());

            case PURCHASE -> new PurchaseTransaction(
                    TransactionId.of(doc.id()),
                    PortfolioId.of(doc.portfolioId()),
                    Ticker.of(doc.ticker()),
                    ShareQuantity.of(doc.quantity()),
                    Price.of(doc.unitPrice()),
                    Money.of(doc.totalAmount()),
                    doc.createdAt());

            case SALE -> new SaleTransaction(
                    TransactionId.of(doc.id()),
                    PortfolioId.of(doc.portfolioId()),
                    Ticker.of(doc.ticker()),
                    ShareQuantity.of(doc.quantity()),
                    Price.of(doc.unitPrice()),
                    Money.of(doc.totalAmount()),
                    Money.of(doc.profit()),
                    doc.createdAt());
        };
    }

    public static TransactionDocument toDocument(Transaction tx) {
        return new TransactionDocument(
                tx.id().value(),
                tx.portfolioId().value(),
                tx.type(),
                tx.ticker() != null ? tx.ticker().value() : null,
                tx.quantity().value(),
                tx.unitPrice() != null ? tx.unitPrice().value() : null,
                tx.totalAmount().amount(),
                tx.profit().amount(),
                tx.createdAt()
        );
    }
}
