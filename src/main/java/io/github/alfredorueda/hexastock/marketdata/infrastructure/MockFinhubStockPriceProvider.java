package io.github.alfredorueda.hexastock.marketdata.infrastructure;

import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Instant;

/**
 * Returns a random but reasonable price (between 10 and 1000 USD) for any ticker.
 *
 * <p>Active only with the {@code mockfinhub} Spring profile, so the application and
 * its tests run without network access or API keys. It does not cache: every call
 * returns a new random price.</p>
 */
@Component
@Profile("mockfinhub")
public class MockFinhubStockPriceProvider implements StockPriceProvider {
    private final SecureRandom random = new SecureRandom();

    @Override
    public StockPrice fetchStockPrice(Ticker ticker) {
        // Generate a random price between $10 and $1000
        double priceValue = 10.0 + (990.0 * random.nextDouble());
        return new StockPrice(
            ticker,
            Price.of(priceValue),
            Instant.now()
        );
    }
}
