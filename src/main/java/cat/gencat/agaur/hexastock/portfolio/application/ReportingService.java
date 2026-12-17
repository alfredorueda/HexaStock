package cat.gencat.agaur.hexastock.portfolio.application;

import cat.gencat.agaur.hexastock.marketdata.application.StockPriceService;
import cat.gencat.agaur.hexastock.marketdata.domain.StockPrice;
import cat.gencat.agaur.hexastock.portfolio.domain.Holding;
import cat.gencat.agaur.hexastock.portfolio.domain.HoldingPerformanceCalculator;
import cat.gencat.agaur.hexastock.portfolio.domain.Portfolio;
import cat.gencat.agaur.hexastock.portfolio.domain.Transaction;
import cat.gencat.agaur.hexastock.portfolio.persistence.PortfolioRepository;
import cat.gencat.agaur.hexastock.portfolio.persistence.TransactionRepository;
import cat.gencat.agaur.hexastock.shared.domain.Price;
import cat.gencat.agaur.hexastock.shared.domain.Ticker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The holdings performance report: for each stock, how many shares were bought and are
 * left, the average purchase price, the current price, and the realised and unrealised
 * gains.
 *
 * <p>The service gathers the data and the domain does the arithmetic:</p>
 * <ol>
 *   <li>load the portfolio (or answer 404) and its full transaction history;</li>
 *   <li>get the current price of every stock it holds, even holdings already sold out;</li>
 *   <li>pass everything to {@link HoldingPerformanceCalculator}.</li>
 * </ol>
 *
 * <p>Prices are fetched one ticker after another. The real providers cache each quote,
 * so a repeated report reuses recent prices. A provider failure propagates (503).</p>
 */
@Service
public class ReportingService {

    private final PortfolioRepository portfolios;
    private final TransactionRepository transactions;
    private final StockPriceService stockPriceService;
    private final HoldingPerformanceCalculator calculator = new HoldingPerformanceCalculator();

    public ReportingService(PortfolioRepository portfolios,
                            TransactionRepository transactions,
                            StockPriceService stockPriceService) {
        this.portfolios = portfolios;
        this.transactions = transactions;
        this.stockPriceService = stockPriceService;
    }

    /**
     * @throws PortfolioNotFoundException if there is no portfolio with this id
     * @throws cat.gencat.agaur.hexastock.marketdata.domain.ExternalApiException if a price is not available
     */
    @Transactional(readOnly = true)
    public List<HoldingPerformanceResponse> getHoldingsPerformance(String portfolioId) {
        Portfolio portfolio = portfolios.findById(portfolioId)
                .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));

        List<Transaction> history = transactions.findByPortfolioId(portfolioId);

        Set<Ticker> tickers = portfolio.getHoldings().stream()
                .map(Holding::getTicker)
                .collect(Collectors.toSet());
        Map<Ticker, StockPrice> quotes = stockPriceService.getPrices(tickers);

        // The calculator only needs the prices, not the rest of each quote.
        Map<Ticker, Price> currentPrices = new HashMap<>();
        quotes.forEach((ticker, quote) -> {
            if (quote != null) {
                currentPrices.put(ticker, quote.price());
            }
        });

        return calculator.getHoldingsPerformance(portfolio, history, currentPrices).stream()
                .map(HoldingPerformanceResponse::from)
                .toList();
    }
}
