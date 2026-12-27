package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.shared.application.RetryOnWriteConflict;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioStockOperationsUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.domain.ConflictQuantityException;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.SellResult;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import jakarta.transaction.Transactional;

/**
 * PortfolioStockOperationsService implements the core use cases for stock trading operations.
 * 
 * <p>In hexagonal architecture terms, this is an <strong>application service</strong> that:
 * <ul>
 *   <li>Implements a primary port ({@link PortfolioStockOperationsUseCase}) to be used by driving adapters</li>
 *   <li>Uses secondary ports ({@link PortfolioPort}, {@link TransactionPort}) and the market-data contract ({@link GetStockPriceUseCase}) 
 *       to communicate with driven adapters</li>
 * </ul>
 * </p>
 * 
 * <p>This service orchestrates stock trading operations by:
 * <ul>
 *   <li>Retrieving current stock prices from the market-data feature</li>
 *   <li>Executing buy and sell operations on portfolios</li>
 *   <li>Recording transactions for auditing and tracking purposes</li>
 *   <li>Calculating profits/losses for sell operations using FIFO accounting</li>
 * </ul>
 * </p>
 * 
 * <p>The service ensures that all operations are transactional, maintaining data consistency
 * between the portfolio state, stock prices, and transaction records.</p>
 */

@Transactional
public class PortfolioStockOperationsService implements PortfolioStockOperationsUseCase {

    /**
     * The secondary port used to persist and retrieve portfolios.
     */
    private final PortfolioPort portfolioPort;
    
    /**
     * The secondary port used to record financial transactions.
     */
    private final TransactionPort transactionPort;
    
    /**
     * The market-data use case that supplies current stock prices.
     */
    private final GetStockPriceUseCase getStockPriceUseCase;

    /**
     * Loads a portfolio only if it belongs to the user who asks.
     */
    private final OwnedPortfolios ownedPortfolios;

    /**
     * Constructs a new PortfolioStockOperationsService with the ports it needs.
     * 
     * @param portfolioPort The port for portfolio persistence operations
     * @param getStockPriceUseCase The market-data use case that supplies current stock prices
     * @param transactionPort The port for transaction recording operations
     */
    public PortfolioStockOperationsService(PortfolioPort portfolioPort, GetStockPriceUseCase getStockPriceUseCase, TransactionPort transactionPort) {
        this.portfolioPort = portfolioPort;
        this.getStockPriceUseCase = getStockPriceUseCase;
        this.transactionPort = transactionPort;
        this.ownedPortfolios = new OwnedPortfolios(portfolioPort);
    }

    /**
     * Buys shares of a stock for a portfolio.
     * 
     * <p>This method:
     * <ol>
     *   <li>Retrieves the specified portfolio</li>
     *   <li>Gets the current price of the stock</li>
     *   <li>Executes the buy operation on the portfolio domain object</li>
     *   <li>Saves the updated portfolio</li>
     *   <li>Creates and saves a purchase transaction record</li>
     * </ol>
     * </p>
     * 
     * @param user The signed-in user
     * @param portfolioId The ID of the portfolio to buy stock for
     * @param ticker The ticker symbol of the stock to buy
     * @param quantity The number of shares to buy
     * @throws PortfolioNotFoundException if the user has no such portfolio
     * @throws InvalidQuantityException if the quantity is not positive
     * @throws io.github.alfredorueda.hexastock.portfolio.domain.InsufficientFundsException if there are insufficient funds for the purchase
     */
    @Override
    @RetryOnWriteConflict
    public void buyStock(UserId user, PortfolioId portfolioId, Ticker ticker, ShareQuantity quantity) {
        Portfolio portfolio = ownedPortfolios.load(user, portfolioId);

        StockPrice stockPrice = getStockPriceUseCase.getPrice(ticker);
        Price price = stockPrice.price();

        portfolio.buy(ticker, quantity, price);
        portfolioPort.savePortfolio(portfolio);

        Transaction transaction = Transaction.createPurchase(portfolioId, ticker, quantity, price);
        transactionPort.save(transaction);
    }

    /**
     * Sells shares of a stock from a portfolio.
     * 
     * <p>This method:
     * <ol>
     *   <li>Retrieves the specified portfolio</li>
     *   <li>Gets the current price of the stock</li>
     *   <li>Executes the sell operation on the portfolio domain object</li>
     *   <li>Saves the updated portfolio</li>
     *   <li>Creates and saves a sale transaction record with profit/loss information</li>
     *   <li>Returns the SellResult with financial details of the sale</li>
     * </ol>
     * </p>
     * 
     * <p>The sale follows FIFO (First-In-First-Out) accounting principles,
     * selling the oldest shares first to calculate cost basis and profit.</p>
     * 
     * @param user The signed-in user
     * @param portfolioId The ID of the portfolio to sell stock from
     * @param ticker The ticker symbol of the stock to sell
     * @param quantity The number of shares to sell
     * @return A SellResult containing proceeds, cost basis, and profit information
     * @throws PortfolioNotFoundException if the user has no such portfolio
     * @throws InvalidQuantityException if the quantity is not positive
     * @throws io.github.alfredorueda.hexastock.portfolio.domain.HoldingNotFoundException if the ticker is not found in holdings
     * @throws ConflictQuantityException if trying to sell more shares than owned
     */
    @Override
    @RetryOnWriteConflict
    public SellResult sellStock(UserId user, PortfolioId portfolioId, Ticker ticker, ShareQuantity quantity) {
        Portfolio portfolio = ownedPortfolios.load(user, portfolioId);

        StockPrice stockPrice = getStockPriceUseCase.getPrice(ticker);
        Price price = stockPrice.price();

        SellResult sellResult = portfolio.sell(ticker, quantity, price);
        portfolioPort.savePortfolio(portfolio);

        Transaction transaction = Transaction.createSale(
                portfolioId, ticker, quantity, price, sellResult.proceeds(), sellResult.profit());
        transactionPort.save(transaction);

        return sellResult;
    }
}
