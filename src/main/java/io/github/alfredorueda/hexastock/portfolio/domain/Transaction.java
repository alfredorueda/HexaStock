package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * One line of a portfolio's history: a deposit, a withdrawal, a purchase or a sale.
 *
 * <p>A transaction is written once and never changed (there are no setters). The
 * services create it right after the portfolio changes, with one of the four factory
 * methods; each one checks the fields that its kind needs.</p>
 *
 * <p><strong>Why not part of the Portfolio aggregate?</strong> The history only grows
 * and can become long. Keeping it in its own table, linked by {@code portfolioId}
 * rather than by a JPA relationship, means a purchase does not load every past
 * transaction. No business rule of the portfolio needs the history.</p>
 *
 * <p><strong>One class, one table.</strong> The table is shared by the four kinds and
 * the {@link TransactionType} column tells them apart. Fields that do not apply are
 * empty: a deposit has no ticker or unit price, its quantity is zero, and only a sale
 * has a profit other than zero. (The hexagonal branch models the four kinds as four
 * Java types instead, because its domain model does not have to match the table.)</p>
 *
 * <p>The table is called {@code portfolio_transaction} because {@code TRANSACTION} is a
 * reserved word in SQL.</p>
 */
@Entity
@Table(name = "portfolio_transaction")
public class Transaction {

    @Id
    private String id;

    private String portfolioId;

    @Enumerated(EnumType.STRING)
    private TransactionType type;

    /** The stock bought or sold; {@code null} for deposits and withdrawals. */
    private Ticker ticker;

    /** Shares bought or sold; zero for deposits and withdrawals. */
    private ShareQuantity quantity;

    /** Price per share; {@code null} for deposits and withdrawals. */
    private Price unitPrice;

    /** Cash moved: the deposit, the withdrawal, the purchase cost or the sale proceeds. */
    private Money totalAmount;

    /** Realised profit of a sale; zero for every other kind. */
    private Money profit;

    private LocalDateTime createdAt;

    protected Transaction() {
        // for JPA
    }

    private Transaction(TransactionType type, String portfolioId, Ticker ticker, ShareQuantity quantity,
                        Price unitPrice, Money totalAmount, Money profit) {
        this.id = UUID.randomUUID().toString();
        this.type = type;
        this.portfolioId = Objects.requireNonNull(portfolioId, "Portfolio id must not be null");
        this.ticker = ticker;
        this.quantity = Objects.requireNonNull(quantity, "Quantity must not be null");
        this.unitPrice = unitPrice;
        this.totalAmount = Objects.requireNonNull(totalAmount, "Total amount must not be null");
        this.profit = Objects.requireNonNull(profit, "Profit must not be null");
        this.createdAt = LocalDateTime.now();
    }

    /** Cash put into the portfolio. */
    public static Transaction createDeposit(String portfolioId, Money amount) {
        Objects.requireNonNull(amount, "Total amount must not be null");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("Deposit amount must be positive");
        }
        return new Transaction(TransactionType.DEPOSIT, portfolioId,
                null, ShareQuantity.ZERO, null, amount, Money.ZERO);
    }

    /** Cash taken out of the portfolio. */
    public static Transaction createWithdrawal(String portfolioId, Money amount) {
        Objects.requireNonNull(amount, "Total amount must not be null");
        if (!amount.isPositive()) {
            throw new IllegalArgumentException("Withdrawal amount must be positive");
        }
        return new Transaction(TransactionType.WITHDRAWAL, portfolioId,
                null, ShareQuantity.ZERO, null, amount, Money.ZERO);
    }

    /** Shares bought; the total amount is {@code unitPrice × quantity}. */
    public static Transaction createPurchase(String portfolioId, Ticker ticker,
                                             ShareQuantity quantity, Price unitPrice) {
        Objects.requireNonNull(ticker, "Ticker must not be null for a purchase");
        Objects.requireNonNull(quantity, "Quantity must not be null");
        Objects.requireNonNull(unitPrice, "Unit price must not be null for a purchase");
        if (!quantity.isPositive()) {
            throw new IllegalArgumentException("Purchase quantity must be positive");
        }
        return new Transaction(TransactionType.PURCHASE, portfolioId,
                ticker, quantity, unitPrice, unitPrice.multiply(quantity), Money.ZERO);
    }

    /** Shares sold, with the proceeds and the realised profit of the sale. */
    public static Transaction createSale(String portfolioId, Ticker ticker,
                                         ShareQuantity quantity, Price unitPrice,
                                         Money totalAmount, Money profit) {
        Objects.requireNonNull(ticker, "Ticker must not be null for a sale");
        Objects.requireNonNull(quantity, "Quantity must not be null");
        Objects.requireNonNull(unitPrice, "Unit price must not be null for a sale");
        Objects.requireNonNull(profit, "Profit must not be null for a sale");
        if (!quantity.isPositive()) {
            throw new IllegalArgumentException("Sale quantity must be positive");
        }
        return new Transaction(TransactionType.SALE, portfolioId,
                ticker, quantity, unitPrice, totalAmount, profit);
    }

    public String getId() {
        return id;
    }

    public String getPortfolioId() {
        return portfolioId;
    }

    public TransactionType getType() {
        return type;
    }

    public Ticker getTicker() {
        return ticker;
    }

    public ShareQuantity getQuantity() {
        return quantity;
    }

    public Price getUnitPrice() {
        return unitPrice;
    }

    public Money getTotalAmount() {
        return totalAmount;
    }

    public Money getProfit() {
        return profit;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
