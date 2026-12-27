package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.portfolio.domain.reporting.HoldingPerformance;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.ReportingUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.domain.Holding;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.HoldingPerformanceCalculator;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import jakarta.transaction.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Coordinates portfolio/history loading and quote lookup, then delegates
 * reporting arithmetic to {@link HoldingPerformanceCalculator}.
 *
 * <p>Market data quotes the tickers one after another. That alone is not rate
 * limiting. Real provider adapters cache each ticker in the stockPrices cache,
 * so a repeated report reuses recent quotes. Provider exceptions propagate.</p>
 *
 * <p>The request loads full history and the portfolio graph. Performance depends
 * on their sizes, quote/cache behavior, database work, contention and concurrent
 * requests. No universal transaction-count capacity threshold is established.
 * Dedicated query ports or projections are possible future designs.</p>
 */
@Transactional
public class ReportingService implements ReportingUseCase {

    private final TransactionPort transactionPort;
    private final GetStockPriceUseCase getStockPriceUseCase;
    private final OwnedPortfolios ownedPortfolios;
    private final HoldingPerformanceCalculator holdingPerformanceCalculator;

    public ReportingService(TransactionPort transactionPort,
                            GetStockPriceUseCase getStockPriceUseCase,
                            PortfolioPort portfolioPort,
                            HoldingPerformanceCalculator holdingPerformanceCalculator) {
        this.transactionPort = transactionPort;
        this.getStockPriceUseCase = getStockPriceUseCase;
        this.ownedPortfolios = new OwnedPortfolios(portfolioPort);
        this.holdingPerformanceCalculator = holdingPerformanceCalculator;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Orchestration steps:</p>
     * <ol>
     *   <li>Load the portfolio aggregate (or throw if the user has no such portfolio).</li>
     *   <li>Load the full transaction list for this portfolio.</li>
     *   <li>Collect the distinct tickers from the portfolio's holdings.</li>
     *   <li>Fetch live prices for those tickers (sequentially — see class-level doc).</li>
     *   <li>Delegate to {@link HoldingPerformanceCalculator} for aggregation and remaining-lot calculations.</li>
     * </ol>
     */
    @Override
    public List<HoldingPerformance> getHoldingsPerformance(UserId user, String portfolioId) {
        var id = PortfolioId.of(portfolioId);

        var portfolio = ownedPortfolios.load(user, id);

        var transactions = transactionPort.getTransactionsByPortfolioId(id);

        // Collect holding tickers, including empty holdings retained after liquidation.
        var tickers = portfolio.getHoldings().stream()
                .map(Holding::getTicker)
                .collect(Collectors.toSet());

        var quotes = getStockPriceUseCase.getPrices(tickers);

        // The domain calculator works with prices only; quote metadata stays here.
        var currentPrices = new HashMap<Ticker, Price>();
        quotes.forEach((ticker, quote) -> {
            if (quote != null) {
                currentPrices.put(ticker, quote.price());
            }
        });

        return holdingPerformanceCalculator.getHoldingsPerformance(
                portfolio, transactions, currentPrices);
    }
}