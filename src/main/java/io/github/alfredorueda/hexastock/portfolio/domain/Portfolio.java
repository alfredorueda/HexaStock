package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException;
import io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Portfolio represents an investment portfolio owned by an individual.
 * 
 * <p>In DDD terms, this is an <strong>Aggregate Root</strong> that encapsulates a collection of Holdings
 * and provides operations coordinating cash and holdings. It is the only way in: the methods
 * that change a {@link Holding} or a {@link Lot} are package-private, so code outside
 * {@code portfolio.domain} can read the children but cannot buy, sell or reduce on them. Rebuilding a stored
 * portfolio ({@link #addHolding}, {@link Holding#addLotFromPersistence} and the constructors
 * that take an id) is left to the persistence adapters, and ArchUnit rule 13 checks it.</p>
 * 
 * <p>The Portfolio domain object represents a personal investment account where users can:</p>
 * <ul>
 *   <li>Deposit and withdraw money (cash management)</li>
 *   <li>Buy and sell stocks (investment management)</li>
 *   <li>Track holdings (stocks owned) and their performance</li>
 *   <li>Provide current state for reporting alongside separately stored history</li>
 * </ul>
 * 
 * <p>Portfolio enforces critical business rules including:</p>
 * <ul>
 *   <li>Preventing purchases with insufficient funds</li>
 *   <li>Ensuring all financial operations use valid positive amounts</li>
 *   <li>Maintaining consistency between holdings and available cash</li>
 *   <li>Proper tracking of profits/losses during sell operations</li>
 * </ul>
 * 
 * <p>This entity forms the central component of the investment management domain,
 * connecting users to their financial assets and activities.</p>
 */
public class Portfolio {
    private static final int MAX_NAME_LENGTH = 60;

    /**
     * Unique identifier for the portfolio.
     */
    private PortfolioId id;
    
    /**
     * The user this portfolio belongs to. It never changes.
     */
    private UserId owner;

    /**
     * The name the owner gave it, to tell their portfolios apart.
     */
    private String name;
    
    /**
     * Current cash balance available for investment or withdrawal.
     */
    private Money balance;
    
    /**
     * Timestamp when the portfolio was created.
     */
    private LocalDateTime createdAt;

    /**
     * Map of all stock holdings in this portfolio, indexed by ticker symbol.
     * Each Holding represents ownership of a particular stock.
     */
    private final Map<Ticker, Holding> holdings = new HashMap<>();

    /**
     * Constructs a Portfolio with the specified attributes.
     *
     * @param id The unique identifier for the portfolio
     * @param owner The user it belongs to
     * @param name The name the owner gave it
     * @param balance The initial cash balance
     * @param createdAt The creation timestamp
     */
    public Portfolio(PortfolioId id, UserId owner, String name, Money balance, LocalDateTime createdAt) {
        Objects.requireNonNull(id, "Portfolio id must not be null");
        Objects.requireNonNull(owner, "Owner must not be null");
        Objects.requireNonNull(name, "Name must not be null");
        Objects.requireNonNull(balance, "Balance must not be null");
        Objects.requireNonNull(createdAt, "Created at must not be null");

        this.id = id;
        this.owner = owner;
        this.name = name;
        this.balance = balance;
        this.createdAt = createdAt;
    }

    /**
     * Factory method to create a new Portfolio instance with a generated ID.
     * 
     * @param owner The user it belongs to
     * @param name The name the owner gives it
     * @return A new Portfolio instance with zero balance and current timestamp
     * @throws InvalidPortfolioNameException if the name is empty or too long
     */
    public static Portfolio create(UserId owner, String name) {
        String given = name == null ? "" : name.strip();
        if (given.isEmpty() || given.length() > MAX_NAME_LENGTH) {
            throw new InvalidPortfolioNameException("Enter a name of 1 to " + MAX_NAME_LENGTH + " characters");
        }
        return new Portfolio(PortfolioId.generate(), owner, given, Money.ZERO, LocalDateTime.now());
    }

    /**
     * Whether this user is the owner. Nobody else may read or change the portfolio.
     */
    public boolean belongsTo(UserId user) {
        return owner.equals(user);
    }

    /**
     * Deposits money into the portfolio's cash balance.
     * 
     * @param money The amount of money to deposit
     * @throws InvalidAmountException if the deposit amount is not positive
     */
    public void deposit(Money money) {
        if (!money.isPositive()) {
            throw new InvalidAmountException("Deposit amount must be positive");
        }
        this.balance = this.balance.add(money);
    }
    
    /**
     * Withdraws money from the portfolio's cash balance.
     * 
     * @param money The amount of money to withdraw
     * @throws InvalidAmountException if the withdrawal amount is not positive
     * @throws InsufficientFundsException if there are insufficient funds for the withdrawal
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
     * Buys shares of a stock for the portfolio.
     * 
     * <p>This method:</p>
     * <ol>
     *   <li>Validates positive quantity; price validation belongs to the Price type</li>
     *   <li>Checks if there are sufficient funds for the purchase</li>
     *   <li>Finds or creates a Holding for the ticker</li>
     *   <li>Adds the purchased shares to the Holding</li>
     *   <li>Reduces the cash balance by the purchase amount</li>
     * </ol>
     * 
     * @param ticker The ticker symbol of the stock to buy
     * @param quantity The number of shares to buy
     * @param price The price per share
     * @throws InvalidQuantityException if the quantity is not positive, or too large to add to the shares held
     * @throws InsufficientFundsException if there are insufficient funds for the purchase
     */
    public void buy(Ticker ticker, ShareQuantity quantity, Price price) {
        // ShareQuantity allows zero for domain state (e.g. depleted lots, arithmetic results).
        // Operational commands like buy require strictly positive quantities.
        // See ShareQuantity Javadoc — "Design Note: Why Zero Is Allowed".
        if (!quantity.isPositive()) {
            throw new InvalidQuantityException("Quantity must be positive");
        }

        Money totalCost = price.multiply(quantity);
        if (balance.isLessThan(totalCost)) {
            throw new InsufficientFundsException("Insufficient funds to buy " + quantity + " shares of " + ticker);
        }

        Holding holding = findOrCreateHolding(ticker);
        holding.buy(quantity, price);
        balance = balance.subtract(totalCost);
    }

    /**
     * Sells shares of a stock from the portfolio.
     * 
     * <p>This method:</p>
     * <ol>
     *   <li>Validates positive quantity; price validation belongs to the Price type</li>
     *   <li>Verifies the ticker exists in the portfolio's holdings</li>
     *   <li>Executes the sale on the appropriate Holding</li>
     *   <li>Increases the cash balance by the sale proceeds</li>
     *   <li>Returns details about the sale, including profit/loss</li>
     * </ol>
     * 
     * <p>The sale follows FIFO (First-In-First-Out) accounting principles,
     * selling the oldest shares first to calculate cost basis and profit.</p>
     * 
     * @param ticker The ticker symbol of the stock to sell
     * @param quantity The number of shares to sell
     * @param price The price per share
     * @return A SellResult containing proceeds, cost basis, and profit information
     * @throws InvalidQuantityException if the quantity is not positive
     * @throws HoldingNotFoundException if the ticker is not found in holdings
     * @throws ConflictQuantityException if trying to sell more shares than owned
     */
    public SellResult sell(Ticker ticker, ShareQuantity quantity, Price price) {
        // ShareQuantity allows zero for domain state (e.g. depleted lots, arithmetic results).
        // Operational commands like sell require strictly positive quantities.
        // See ShareQuantity Javadoc — "Design Note: Why Zero Is Allowed".
        if (!quantity.isPositive()) {
            throw new InvalidQuantityException("Quantity must be positive");
        }

        if (!holdings.containsKey(ticker)) {
            throw new HoldingNotFoundException("Holding not found in portfolio: " + ticker);
        }

        Holding holding = holdings.get(ticker);
        // Validate the resulting balance before any lot can be reduced.
        Money balanceAfterSale = balance.add(price.multiply(quantity));
        SellResult result = holding.sell(quantity, price);
        balance = balanceAfterSale;

        return result;
    }

    /**
     * Finds an existing Holding for the specified ticker or creates a new one if none exists.
     * 
     * @param ticker The ticker symbol to find or create a Holding for
     * @return The existing or newly created Holding
     */
    private Holding findOrCreateHolding(Ticker ticker) {
        return holdings.computeIfAbsent(ticker, Holding::create);
    }

    /**
     * Gets the unique identifier of this portfolio.
     * 
     * @return The portfolio ID
     */
    public PortfolioId getId() {
        return id;
    }
    
    /**
     * Gets the user this portfolio belongs to.
     *
     * @return The owner's user id
     */
    public UserId getOwner() {
        return owner;
    }

    /**
     * Gets the name the owner gave this portfolio.
     *
     * @return The portfolio's name
     */
    public String getName() {
        return name;
    }
    
    /**
     * Gets the current cash balance of the portfolio.
     * 
     * @return The cash balance
     */
    public Money getBalance() {
        return balance;
    }
    
    /**
     * Gets the creation timestamp of the portfolio.
     * 
     * @return The creation timestamp
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    /**
     * Gets a list of all stock holdings in this portfolio.
     * 
     * @return A list of all Holdings
     *
     *
     */
    public List<Holding> getHoldings() {
        return List.copyOf(holdings.values());
    }

    /**
     * Adds a pre-existing Holding to this portfolio.
     * 
     * <p>Used only to rebuild a stored Portfolio: it skips the cash rule, so only the
     * persistence adapters may call it (ArchUnit rule 13).</p>
     * 
     * @param holding The Holding to add
     * @throws EntityExistsException if a Holding for the same ticker already exists
     */
    public void addHolding(Holding holding) {
        if(holdings.containsKey(holding.getTicker()))
            throw new EntityExistsException("Holding " + holding.getTicker() + " already exists");
        holdings.put(holding.getTicker(), holding);
    }

    public Holding getHolding(Ticker key) {
        if(!holdings.containsKey(key))
            throw new HoldingNotFoundException("Holding " + key + " not exists");
        return holdings.get(key);
    }
}