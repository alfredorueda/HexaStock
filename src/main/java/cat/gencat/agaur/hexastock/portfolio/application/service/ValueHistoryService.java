package cat.gencat.agaur.hexastock.portfolio.application.service;

import cat.gencat.agaur.hexastock.marketdata.application.port.in.GetClosingPricesUseCase;
import cat.gencat.agaur.hexastock.portfolio.application.port.in.ValueHistoryUseCase;
import cat.gencat.agaur.hexastock.portfolio.application.port.out.PortfolioPort;
import cat.gencat.agaur.hexastock.portfolio.application.port.out.TransactionPort;
import cat.gencat.agaur.hexastock.portfolio.domain.PortfolioId;
import cat.gencat.agaur.hexastock.portfolio.domain.reporting.ClosingValue;
import cat.gencat.agaur.hexastock.portfolio.domain.reporting.ValueHistoryCalculator;
import cat.gencat.agaur.hexastock.portfolio.domain.transaction.PurchaseTransaction;
import cat.gencat.agaur.hexastock.shared.domain.Price;
import cat.gencat.agaur.hexastock.shared.domain.Ticker;
import cat.gencat.agaur.hexastock.shared.domain.UserId;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;

/**
 * Loads the history of a portfolio, asks market data for the closing prices it needs and
 * leaves the arithmetic to {@link ValueHistoryCalculator}.
 */
@Transactional
public class ValueHistoryService implements ValueHistoryUseCase {

    private final OwnedPortfolios ownedPortfolios;
    private final TransactionPort transactionPort;
    private final GetClosingPricesUseCase getClosingPricesUseCase;
    private final ValueHistoryCalculator valueHistoryCalculator;
    private final Clock clock;

    /** @param clock its zone decides when a day ends, so it must be the one that dates the transactions */
    public ValueHistoryService(PortfolioPort portfolioPort,
                               TransactionPort transactionPort,
                               GetClosingPricesUseCase getClosingPricesUseCase,
                               ValueHistoryCalculator valueHistoryCalculator,
                               Clock clock) {
        this.ownedPortfolios = new OwnedPortfolios(portfolioPort);
        this.transactionPort = transactionPort;
        this.getClosingPricesUseCase = getClosingPricesUseCase;
        this.valueHistoryCalculator = valueHistoryCalculator;
        this.clock = clock;
    }

    @Override
    public List<ClosingValue> getValueHistory(UserId user, PortfolioId portfolioId) {
        PortfolioId id = ownedPortfolios.load(user, portfolioId).getId();
        var transactions = transactionPort.getTransactionsByPortfolioId(id);
        LocalDate yesterday = LocalDate.now(clock).minusDays(1);

        // A stock has no price here before its first purchase: it may not even have been on the market.
        var firstPurchases = new HashMap<Ticker, LocalDate>();
        for (var transaction : transactions) {
            if (transaction instanceof PurchaseTransaction purchase) {
                firstPurchases.merge(purchase.ticker(), purchase.createdAt().toLocalDate(),
                        (a, b) -> a.isBefore(b) ? a : b);
            }
        }
        Map<Ticker, NavigableMap<LocalDate, Price>> closingPrices = new HashMap<>();
        firstPurchases.forEach((ticker, first) -> {
            if (!first.isAfter(yesterday)) {
                closingPrices.put(ticker, getClosingPricesUseCase.getClosingPrices(ticker, first, yesterday));
            }
        });
        return valueHistoryCalculator.closingValues(transactions, closingPrices, yesterday);
    }
}
