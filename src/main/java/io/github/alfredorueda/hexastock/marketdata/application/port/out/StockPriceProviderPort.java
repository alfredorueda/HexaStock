package io.github.alfredorueda.hexastock.marketdata.application.port.out;

import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

/**
 * StockPriceProviderPort defines the secondary port for retrieving stock price information.
 * 
 * <p>In hexagonal architecture terms, this is a <strong>secondary port</strong> (output port)
 * that defines how the application core communicates with external stock price providers.
 * It is implemented by driven adapters that connect to actual market data services.</p>
 * 
 * <p>This interface allows the application to:</p>
 * <ul>
 *   <li>Abstract away the details of how stock prices are obtained</li>
 *   <li>Support multiple stock price data sources without changing the application core</li>
 *   <li>Facilitate testing by allowing mock implementations</li>
 * </ul>
 * 
 * <p>Implementations of this interface might connect to:</p>
 * <ul>
 *   <li>Real-time market data APIs (like AlphaVantage, Finnhub, Yahoo Finance)</li>
 *   <li>Historical price databases</li>
 *   <li>Mock data providers for testing</li>
 * </ul>
 *
 * <p>The port has one method on purpose. {@code GetStockPriceService} quotes several
 * tickers by calling it once per ticker, so an adapter that caches quotes sees every
 * lookup and can answer repeated tickers from its cache.</p>
 */
public interface StockPriceProviderPort {

    /**
     * Fetches the current price for a given stock ticker.
     * 
     * <p>This method retrieves the latest available price information for the
     * specified stock from an external data source.</p>
     * 
     * @param ticker The ticker symbol of the stock to get the price for
     * @return A StockPrice object containing the current price and related information
     * @throws RuntimeException if the price cannot be retrieved for any reason
     */
    StockPrice fetchStockPrice(Ticker ticker);
}