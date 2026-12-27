package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.marketdata.application.StockPriceService;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.SellResult;
import io.github.alfredorueda.hexastock.portfolio.domain.Transaction;
import io.github.alfredorueda.hexastock.portfolio.persistence.PortfolioRepository;
import io.github.alfredorueda.hexastock.portfolio.persistence.TransactionRepository;
import io.github.alfredorueda.hexastock.shared.application.RetryOnWriteConflict;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Buying and selling stocks.
 *
 * <p>The service <em>coordinates</em>: it locks the portfolio, gets the current price from
 * the market-data feature, lets the portfolio apply the business rules, and records the
 * operation in the history. The rules themselves (enough cash, enough shares, FIFO)
 * live in the entities, not here.</p>
 *
 * <p>Each method runs in one database transaction. If the price provider fails, or a
 * rule is broken, nothing is saved.</p>
 */
@Service
public class PortfolioStockOperationsService {

    private final PortfolioRepository portfolios;
    private final TransactionRepository transactions;
    private final StockPriceService stockPriceService;

    public PortfolioStockOperationsService(PortfolioRepository portfolios,
                                           TransactionRepository transactions,
                                           StockPriceService stockPriceService) {
        this.portfolios = portfolios;
        this.transactions = transactions;
        this.stockPriceService = stockPriceService;
    }

    /**
     * Buys shares at the current market price.
     *
     * @throws PortfolioNotFoundException if there is no portfolio with this id
     * @throws io.github.alfredorueda.hexastock.portfolio.domain.InsufficientFundsException if the balance is too small
     * @throws io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException if no price is available
     */
    @Transactional
    @RetryOnWriteConflict
    public void buyStock(String portfolioId, Ticker ticker, ShareQuantity quantity) {
        Portfolio portfolio = lockPortfolio(portfolioId);
        Price price = stockPriceService.getPrice(ticker).price();

        portfolio.buy(ticker, quantity, price);

        transactions.save(Transaction.createPurchase(portfolioId, ticker, quantity, price));
    }

    /**
     * Sells shares at the current market price. The portfolio picks the shares with the
     * FIFO rule, which gives the cost basis and the profit.
     *
     * @return proceeds, cost basis and profit of the sale
     * @throws PortfolioNotFoundException if there is no portfolio with this id
     * @throws io.github.alfredorueda.hexastock.portfolio.domain.HoldingNotFoundException if the stock was never bought
     * @throws io.github.alfredorueda.hexastock.portfolio.domain.ConflictQuantityException if there are not enough shares
     * @throws io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException if no price is available
     */
    @Transactional
    @RetryOnWriteConflict
    public SaleResponse sellStock(String portfolioId, Ticker ticker, ShareQuantity quantity) {
        Portfolio portfolio = lockPortfolio(portfolioId);
        Price price = stockPriceService.getPrice(ticker).price();

        SellResult result = portfolio.sell(ticker, quantity, price);

        transactions.save(Transaction.createSale(
                portfolioId, ticker, quantity, price, result.proceeds(), result.profit()));
        return SaleResponse.from(portfolioId, ticker, quantity, result);
    }

    private Portfolio lockPortfolio(String portfolioId) {
        return portfolios.findByIdForUpdate(portfolioId)
                .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
    }
}
