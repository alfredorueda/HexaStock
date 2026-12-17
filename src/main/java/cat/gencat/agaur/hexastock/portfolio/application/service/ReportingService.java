package cat.gencat.agaur.hexastock.portfolio.application.service;

import cat.gencat.agaur.hexastock.portfolio.domain.HoldingPerformance;
import cat.gencat.agaur.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import cat.gencat.agaur.hexastock.portfolio.application.port.in.ReportingUseCase;
import cat.gencat.agaur.hexastock.portfolio.application.port.out.PortfolioPort;
import cat.gencat.agaur.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import cat.gencat.agaur.hexastock.portfolio.application.port.out.TransactionPort;
import cat.gencat.agaur.hexastock.portfolio.domain.Holding;
import cat.gencat.agaur.hexastock.portfolio.domain.HoldingPerformanceCalculator;
import cat.gencat.agaur.hexastock.portfolio.domain.PortfolioId;
import cat.gencat.agaur.hexastock.shared.domain.Ticker;
import cat.gencat.agaur.hexastock.shared.domain.Price;
import jakarta.transaction.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Coordinates portfolio/history loading and quote lookup, then delegates
 * reporting arithmetic to {@link HoldingPerformanceCalculator}.
 *
 * <p>The default set-based quote method calls providers sequentially. That alone
 * is not rate limiting. Real provider adapters cache single-ticker lookups, but
 * the set-based default method calls them from inside the adapter, so this path
 * skips the stockPrices cache. Provider exceptions propagate.</p>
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
    private final PortfolioPort portfolioPort;
    private final HoldingPerformanceCalculator holdingPerformanceCalculator;

    public ReportingService(TransactionPort transactionPort,
                            GetStockPriceUseCase getStockPriceUseCase,
                            PortfolioPort portfolioPort,
                            HoldingPerformanceCalculator holdingPerformanceCalculator) {
        this.transactionPort = transactionPort;
        this.getStockPriceUseCase = getStockPriceUseCase;
        this.portfolioPort = portfolioPort;
        this.holdingPerformanceCalculator = holdingPerformanceCalculator;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Orchestration steps:</p>
     * <ol>
     *   <li>Load the portfolio aggregate (or throw if not found).</li>
     *   <li>Load the full transaction list for this portfolio.</li>
     *   <li>Collect the distinct tickers from the portfolio's holdings.</li>
     *   <li>Fetch live prices for those tickers (sequentially — see class-level doc).</li>
     *   <li>Delegate to {@link HoldingPerformanceCalculator} for aggregation and remaining-lot calculations.</li>
     * </ol>
     */
    @Override
    public List<HoldingPerformance> getHoldingsPerformance(String portfolioId) {
        var id = PortfolioId.of(portfolioId);

        var portfolio = portfolioPort.getPortfolioById(id)
                .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));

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