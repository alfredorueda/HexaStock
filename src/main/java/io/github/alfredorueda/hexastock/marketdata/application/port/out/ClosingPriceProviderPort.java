package io.github.alfredorueda.hexastock.marketdata.application.port.out;

import io.github.alfredorueda.hexastock.marketdata.domain.PriceHistoryUnavailableException;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

import java.time.LocalDate;
import java.util.NavigableMap;

/**
 * Secondary port for past prices: what a share was worth when the market closed each day.
 *
 * <p>It is separate from {@link StockPriceProviderPort} because not every provider of
 * current prices has past ones.</p>
 */
public interface ClosingPriceProviderPort {

    /**
     * Fetches the closing prices of a stock.
     *
     * @param from first day, included
     * @param to   last day, included
     * @return the price of each day on which the market closed; weekends, holidays and
     *         days that have not ended yet are missing
     * @throws PriceHistoryUnavailableException if the provider has no past prices
     */
    NavigableMap<LocalDate, Price> fetchClosingPrices(Ticker ticker, LocalDate from, LocalDate to);
}
