package io.github.alfredorueda.hexastock.marketdata.application.service;

import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import io.github.alfredorueda.hexastock.marketdata.application.port.out.StockPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * GetStockPriceService implements the use case for retrieving stock price information.
 * 
 * <p>In hexagonal architecture terms, this is an <strong>application service</strong> that:
 * <ul>
 *   <li>Implements a primary port ({@link GetStockPriceUseCase}) to be used by driving adapters</li>
 *   <li>Uses a secondary port ({@link StockPriceProviderPort}) to communicate with driven adapters</li>
 * </ul>
 * </p>
 * 
 * <p>This service acts as a simple mediator between the primary and secondary ports,
 * delegating the actual price retrieval to the injected {@link StockPriceProviderPort} implementation.</p>
 * 
 * <p>The service is responsible for:
 * <ul>
 *   <li>Accepting stock price requests from various parts of the application</li>
 *   <li>Delegating to the appropriate external provider to fetch the current price</li>
 *   <li>Returning price information in the domain model format</li>
 * </ul>
 * </p>
 */

public class GetStockPriceService implements GetStockPriceUseCase {

    /**
     * The secondary port used to fetch stock prices from an external provider.
     */
    private final StockPriceProviderPort stockPriceProviderPort;

    /**
     * Constructs a new GetStockPriceService with the required secondary port.
     * 
     * @param stockPriceProviderPort The secondary port that will provide stock price data
     */
    public GetStockPriceService(StockPriceProviderPort stockPriceProviderPort) {
        this.stockPriceProviderPort = stockPriceProviderPort;
    }

    /**
     * Retrieves the current price for a given stock ticker.
     * 
     * <p>This method delegates to the injected {@link StockPriceProviderPort} to fetch
     * the current price information for the specified ticker.</p>
     * 
     * @param ticker The ticker symbol of the stock to get the price for
     * @return A StockPrice object containing the current price and related information
     * @throws RuntimeException if the price cannot be retrieved for any reason
     */
    @Override
    public StockPrice getPrice(Ticker ticker) {
        return stockPriceProviderPort.fetchStockPrice(ticker);
    }

    /**
     * Retrieves the current price of several tickers, asking the provider port
     * once per ticker.
     *
     * <p>Each lookup is a separate call on the port, so a caching adapter (the real
     * providers cache quotes by ticker) answers repeated tickers from its cache,
     * exactly as it does for {@link #getPrice(Ticker)}. The lookups run one after
     * another; the first failure propagates and no partial result is returned.</p>
     *
     * @param tickers the ticker symbols to quote
     * @return one quote per requested ticker
     */
    @Override
    public Map<Ticker, StockPrice> getPrices(Set<Ticker> tickers) {
        return tickers.stream()
                .collect(Collectors.toMap(Function.identity(), stockPriceProviderPort::fetchStockPrice));
    }
}
