package cat.gencat.agaur.hexastock.marketdata.application;

import cat.gencat.agaur.hexastock.marketdata.domain.StockPrice;
import cat.gencat.agaur.hexastock.marketdata.infrastructure.StockPriceProvider;
import cat.gencat.agaur.hexastock.shared.domain.Ticker;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The entry point of the market-data feature: current stock prices.
 *
 * <p>The stock price controller uses it, and so does the portfolio feature (to buy,
 * to sell and for the holdings report). Other features call this service; they never
 * talk to a {@link StockPriceProvider} directly.</p>
 *
 * <p><strong>Where is the cache?</strong> On the real providers, not here. Each lookup,
 * single or in a set, is a separate call on the provider bean, so it goes through
 * Spring's cache proxy. If this service cached {@link #getPrice(Ticker)} and
 * {@link #getPrices(Set)} called it with {@code this.getPrice(...)}, that internal
 * call would skip the proxy and never be cached.</p>
 */
@Service
public class StockPriceService {

    private final StockPriceProvider stockPriceProvider;

    public StockPriceService(StockPriceProvider stockPriceProvider) {
        this.stockPriceProvider = stockPriceProvider;
    }

    /**
     * Returns the current price of one stock.
     *
     * @param ticker the stock to quote
     * @return the current price
     * @throws cat.gencat.agaur.hexastock.marketdata.domain.ExternalApiException if the
     *         provider fails
     */
    public StockPrice getPrice(Ticker ticker) {
        return stockPriceProvider.fetchStockPrice(ticker);
    }

    /**
     * Returns the current price of several stocks, asking the provider once per ticker.
     *
     * <p>The lookups run one after another. The first failure propagates and no partial
     * result is returned.</p>
     *
     * @param tickers the stocks to quote
     * @return one price per requested ticker
     */
    public Map<Ticker, StockPrice> getPrices(Set<Ticker> tickers) {
        return tickers.stream()
                .collect(Collectors.toMap(Function.identity(), stockPriceProvider::fetchStockPrice));
    }
}
