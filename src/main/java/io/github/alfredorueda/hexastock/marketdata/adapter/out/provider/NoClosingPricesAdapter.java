package io.github.alfredorueda.hexastock.marketdata.adapter.out.provider;

import io.github.alfredorueda.hexastock.marketdata.application.port.out.ClosingPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.domain.PriceHistoryUnavailableException;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.NavigableMap;

/**
 * Stands in for the providers whose adapters only ask for current prices. It says so
 * instead of inventing past ones. Everything else works as before.
 */
@Component
@Profile("!demomarket")
public class NoClosingPricesAdapter implements ClosingPriceProviderPort {

    @Override
    public NavigableMap<LocalDate, Price> fetchClosingPrices(Ticker ticker, LocalDate from, LocalDate to) {
        throw new PriceHistoryUnavailableException();
    }
}
