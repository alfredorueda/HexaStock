package io.github.alfredorueda.hexastock.marketdata.application.port.in;

import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

import java.util.Map;
import java.util.Set;

/**
 * GetStockPriceUseCase defines the primary port for retrieving stock price information.
 * 
 * <p>In hexagonal architecture terms, this is a <strong>primary port</strong> (input port)
 * that defines an interface through which the application core can be driven. It
 * encapsulates the use case of retrieving the current price of a stock.</p>
 * 
 * <p>It is also the <strong>published contract</strong> of the market-data feature:
 * other features (for example, portfolio buying, selling and reporting) obtain
 * quotes only through this interface. They never use the market-data outbound
 * port or its provider adapters directly.</p>
 *
 * <p>{@link io.github.alfredorueda.hexastock.marketdata.application.service.GetStockPriceService}
 * implements it. Driving adapters such as the stock REST controller call it.</p>
 */
public interface GetStockPriceUseCase {

    /**
     * Retrieves the current price for a given stock ticker.
     * 
     * @param ticker The ticker symbol of the stock to get the price for
     * @return A StockPrice object containing the current price and related information
     * @throws RuntimeException if the price cannot be retrieved for any reason
     */
    StockPrice getPrice(Ticker ticker);

    /**
     * Retrieves the current price of several tickers.
     *
     * @param tickers the ticker symbols to quote
     * @return one quote per requested ticker
     * @throws RuntimeException if a price cannot be retrieved
     */
    Map<Ticker, StockPrice> getPrices(Set<Ticker> tickers);
}
