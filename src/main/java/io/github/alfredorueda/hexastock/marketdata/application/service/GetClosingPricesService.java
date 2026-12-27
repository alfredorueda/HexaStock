package io.github.alfredorueda.hexastock.marketdata.application.service;

import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetClosingPricesUseCase;
import io.github.alfredorueda.hexastock.marketdata.application.port.out.ClosingPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.InvalidPeriodException;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.NavigableMap;

/** Completes what the provider knows with the last close before the period, so that no day is left without a price. */
public class GetClosingPricesService implements GetClosingPricesUseCase {

    /** Longer than any run of days without trading. */
    static final int LOOK_BACK_DAYS = 10;

    /** Keeps the size of one answer within reason. */
    static final int MAX_YEARS = 30;

    private final ClosingPriceProviderPort closingPriceProviderPort;

    public GetClosingPricesService(ClosingPriceProviderPort closingPriceProviderPort) {
        this.closingPriceProviderPort = closingPriceProviderPort;
    }

    @Override
    public NavigableMap<LocalDate, Price> getClosingPrices(Ticker ticker, LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            throw new InvalidPeriodException("The period ends (" + to + ") before it starts (" + from + ")");
        }
        if (ChronoUnit.YEARS.between(from, to) >= MAX_YEARS) {
            throw new InvalidPeriodException("The period must be shorter than " + MAX_YEARS + " years");
        }
        var closes = closingPriceProviderPort.fetchClosingPrices(ticker, from.minusDays(LOOK_BACK_DAYS), to);
        LocalDate first = closes.floorKey(from);
        if (first == null) {
            throw new ExternalApiException("The price provider has no closing price of " + ticker.value() + " for " + from);
        }
        return closes.tailMap(first, true);
    }
}
