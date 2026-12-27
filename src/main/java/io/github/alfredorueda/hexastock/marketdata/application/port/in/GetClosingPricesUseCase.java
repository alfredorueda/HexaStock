package io.github.alfredorueda.hexastock.marketdata.application.port.in;

import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.InvalidPeriodException;
import io.github.alfredorueda.hexastock.marketdata.domain.PriceHistoryUnavailableException;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

import java.time.LocalDate;
import java.util.NavigableMap;

/**
 * Primary port for past prices, and the part of the public contract of market data that
 * other features use to value something on a past day.
 */
public interface GetClosingPricesUseCase {

    /**
     * Gives the closing prices needed to value a stock on any day of a period.
     *
     * <p>A day without trading keeps the price of the last close before it. For that reason
     * the first entry is the last close <em>on or before</em> {@code from}: with a period
     * that starts on a Sunday, the one of Friday. {@code floorEntry(day)} is then the price
     * of every day of the period.</p>
     *
     * @param from first day, included
     * @param to   last day, included
     * @throws InvalidPeriodException if the period ends before it starts or is too long
     * @throws PriceHistoryUnavailableException if the active provider has no past prices
     * @throws ExternalApiException if the provider fails or does not know the price at the start
     */
    NavigableMap<LocalDate, Price> getClosingPrices(Ticker ticker, LocalDate from, LocalDate to);
}
