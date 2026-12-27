package io.github.alfredorueda.hexastock.marketdata.infrastructure;

import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("fast")
@DisplayName("MockFinhubStockPriceProvider – unit tests")
class MockFinhubStockPriceProviderTest {

    private final MockFinhubStockPriceProvider provider = new MockFinhubStockPriceProvider();

    @Test
    @DisplayName("returns a StockPrice with the requested ticker")
    void returnsCorrectTicker() {
        StockPrice result = provider.fetchStockPrice(Ticker.of("AAPL"));

        assertThat(result.ticker()).isEqualTo(Ticker.of("AAPL"));
        assertThat(result.time()).isNotNull();
    }

    @Test
    @DisplayName("returns a price within the expected random range [10, 1000]")
    void returnsPriceInRange() {
        StockPrice result = provider.fetchStockPrice(Ticker.of("MSFT"));

        double price = result.price().value().doubleValue();
        assertThat(price).isBetween(10.0, 1000.0);
    }
}
