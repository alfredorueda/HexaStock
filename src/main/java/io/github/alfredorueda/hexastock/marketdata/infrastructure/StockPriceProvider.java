package io.github.alfredorueda.hexastock.marketdata.infrastructure;

import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

/**
 * Something that can tell us the current price of a stock.
 *
 * <p>There are three implementations, and a Spring profile chooses which one runs:</p>
 * <ul>
 *   <li>{@code finhub}: {@link FinhubStockPriceProvider}, the Finnhub REST API;</li>
 *   <li>{@code alphaVantage}: {@link AlphaVantageStockPriceProvider}, the Alpha Vantage REST API;</li>
 *   <li>{@code mockfinhub}: {@link MockFinhubStockPriceProvider}, random prices, no network.</li>
 * </ul>
 *
 * <p>The interface lets {@code StockPriceService} work with any of them. It has one
 * method on purpose: the service quotes several tickers by calling it once per ticker,
 * so a provider that caches quotes sees every lookup and can answer repeated tickers
 * from its cache.</p>
 *
 * <p>Coming from the Internet Applications Laboratory course (IAL in English, LAI in
 * Catalan)? This is the same idea as {@code PaymentProvider} and
 * {@code RestPaymentProvider}: a small interface and a class that makes the HTTP call.
 * They live in {@code infrastructure}, the package IAL's {@code account} feature uses
 * for its {@code BCryptPasswordHasher}: technical code that talks to something outside
 * our own database.</p>
 */
public interface StockPriceProvider {

    /**
     * Fetches the current price of one stock.
     *
     * @param ticker the stock to quote
     * @return the current price and the moment it was read
     * @throws io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException if the
     *         provider cannot be reached or answers with something unusable
     */
    StockPrice fetchStockPrice(Ticker ticker);
}
