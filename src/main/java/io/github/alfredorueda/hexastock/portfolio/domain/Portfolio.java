package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException;
import io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * An investment portfolio: an owner, a cash balance and the stocks bought with it.
 *
 * <p>Portfolio is a <strong>rich JPA entity</strong>, as in the Internet
 * Applications Laboratory course (IAL in English, LAI in Catalan): the same class is stored
 * in the database and enforces the business rules. It is also the
 * <strong>aggregate root</strong>: its {@link Holding}s and their {@link Lot}s change
 * only through the methods of this class, so these rules always hold:</p>
 * <ul>
 *   <li>deposits, withdrawals, purchases and sales use positive amounts and quantities;</li>
 *   <li>the balance never goes below zero (no withdrawal or purchase without funds);</li>
 *   <li>you can only sell shares you own, oldest first (FIFO, see {@link Holding}).</li>
 * </ul>
 *
 * <p>There are no setters. The services load a portfolio, call one of these methods and
 * JPA writes the changes when the transaction commits.</p>
 */
@Entity
@Table(name = "portfolio")
public class Portfolio {

    @Id
    private String id;

    private String ownerName;

    /** Cash available to buy stocks or to withdraw. */
    private Money balance;

    private LocalDateTime createdAt;

    /**
     * The stocks this portfolio owns: one holding per ticker. A holding stays in the
     * list even after all its shares are sold.
     *
     * <p>The {@code holding} table has the foreign key {@code portfolio_id}. Cascade and
     * orphan removal mean holdings are saved and deleted together with their portfolio.</p>
     */
    // @BatchSize: when several portfolios are in the persistence context, Hibernate
    // loads up to 30 holdings collections with one IN query instead of one SELECT
    // per portfolio (N+1 queries become ⌈N/30⌉ + 1).
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "portfolio_id")
    @BatchSize(size = 30)
    private List<Holding> holdings = new ArrayList<>();

    protected Portfolio() {
        // for JPA
    }

    private Portfolio(String id, String ownerName, Money balance, LocalDateTime createdAt) {
        this.id = Objects.requireNonNull(id, "Portfolio id must not be null");
        this.ownerName = Objects.requireNonNull(ownerName, "Owner name must not be null");
        this.balance = Objects.requireNonNull(balance, "Balance must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "Created at must not be null");
    }

    /**
     * Creates a new, empty portfolio: a fresh id, zero balance, no holdings.
     *
     * @param ownerName the name of the owner
     * @return the new portfolio, not saved yet
     */
    public static Portfolio create(String ownerName) {
        return new Portfolio(UUID.randomUUID().toString(), ownerName, Money.ZERO, LocalDateTime.now());
    }

    /**
     * Adds cash to the balance.
     *
     * @param money the amount to deposit
     * @throws InvalidAmountException if the amount is not positive
     */
    public void deposit(Money money) {
        if (!money.isPositive()) {
            throw new InvalidAmountException("Deposit amount must be positive");
        }
        this.balance = this.balance.add(money);
    }

    /**
     * Takes cash out of the balance.
     *
     * @param money the amount to withdraw
     * @throws InvalidAmountException if the amount is not positive
     * @throws InsufficientFundsException if the balance is smaller than the amount
     */
    public void withdraw(Money money) {
        if (!money.isPositive()) {
            throw new InvalidAmountException("Withdrawal amount must be positive");
        }
        if (balance.isLessThan(money)) {
            throw new InsufficientFundsException("Insufficient funds for withdrawal");
        }
        this.balance = this.balance.subtract(money);
    }

    /**
     * Buys shares: pays {@code quantity × price} from the balance and records the
     * purchase as a new {@link Lot} of the stock's {@link Holding}.
     *
     * @param ticker the stock to buy
     * @param quantity how many shares
     * @param price the price per share
     * @throws InvalidQuantityException if the quantity is not positive or the total would exceed the share limit
     * @throws InsufficientFundsException if the balance cannot pay for the shares
     */
    public void buy(Ticker ticker, ShareQuantity quantity, Price price) {
        // ShareQuantity allows zero for state (a sold-out lot); a purchase needs at least
        // one share. See the ShareQuantity Javadoc, "Design Note: Why Zero Is Allowed".
        if (!quantity.isPositive()) {
            throw new InvalidQuantityException("Quantity must be positive");
        }

        Money totalCost = price.multiply(quantity);
        if (balance.isLessThan(totalCost)) {
            throw new InsufficientFundsException("Insufficient funds to buy " + quantity + " shares of " + ticker);
        }

        Holding holding = findHolding(ticker).orElseGet(() -> addHolding(ticker));
        holding.buy(quantity, price);
        balance = balance.subtract(totalCost);
    }

    /**
     * Sells shares and adds the proceeds to the balance.
     *
     * <p>The holding decides which shares are sold: the oldest first (FIFO). That choice
     * gives the cost basis and therefore the profit of the sale.</p>
     *
     * @param ticker the stock to sell
     * @param quantity how many shares
     * @param price the price per share
     * @return proceeds, cost basis and profit of the sale
     * @throws InvalidQuantityException if the quantity is not positive
     * @throws HoldingNotFoundException if the portfolio has never owned this stock
     * @throws ConflictQuantityException if the portfolio owns fewer shares than requested
     */
    public SellResult sell(Ticker ticker, ShareQuantity quantity, Price price) {
        // Same rule as buy(): a sale needs at least one share.
        if (!quantity.isPositive()) {
            throw new InvalidQuantityException("Quantity must be positive");
        }

        Holding holding = findHolding(ticker)
                .orElseThrow(() -> new HoldingNotFoundException("Holding not found in portfolio: " + ticker));
        // Validate the resulting balance before any lot can be reduced.
        Money balanceAfterSale = balance.add(price.multiply(quantity));
        SellResult result = holding.sell(quantity, price);
        balance = balanceAfterSale;

        return result;
    }

    private Optional<Holding> findHolding(Ticker ticker) {
        return holdings.stream()
                .filter(holding -> holding.getTicker().equals(ticker))
                .findFirst();
    }

    private Holding addHolding(Ticker ticker) {
        Holding holding = Holding.create(ticker);
        holdings.add(holding);
        return holding;
    }

    public String getId() {
        return id;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public Money getBalance() {
        return balance;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /**
     * Returns the holdings as a read-only copy: adding or removing a holding is not
     * possible from outside.
     */
    public List<Holding> getHoldings() {
        return List.copyOf(holdings);
    }

    /**
     * Returns the holding of one stock.
     *
     * @throws HoldingNotFoundException if the portfolio has never owned this stock
     */
    public Holding getHolding(Ticker ticker) {
        return findHolding(ticker)
                .orElseThrow(() -> new HoldingNotFoundException("Holding " + ticker + " not exists"));
    }
}
