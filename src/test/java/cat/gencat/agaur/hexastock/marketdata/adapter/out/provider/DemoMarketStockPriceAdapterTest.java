package cat.gencat.agaur.hexastock.marketdata.adapter.out.provider;

import cat.gencat.agaur.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("fast")
@DisplayName("Demonstration market")
class DemoMarketStockPriceAdapterTest {

    private static final Instant NOON = Instant.parse("2026-01-15T12:00:00Z");

    private static double priceAt(String ticker, Instant instant) {
        var adapter = new DemoMarketStockPriceAdapter(Clock.fixed(instant, ZoneOffset.UTC));
        return adapter.fetchStockPrice(Ticker.of(ticker)).price().value().doubleValue();
    }

    @Test
    @DisplayName("The same instant always gives the same price")
    void sameInstantSamePrice() {
        assertEquals(priceAt("AAPL", NOON), priceAt("AAPL", NOON));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"AAPL", "KO", "NVDA", "F", "ZZZZZ"})
    @DisplayName("Within fifteen seconds a price moves by less than 4 %")
    void movesSmoothly(String ticker) {
        for (int second = 0; second < 900; second += 15) {
            double before = priceAt(ticker, NOON.plusSeconds(second));
            double after = priceAt(ticker, NOON.plusSeconds(second + 15));
            assertTrue(Math.abs(after / before - 1) < 0.04,
                    ticker + " jumped from " + before + " to " + after);
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"AAPL", "KO", "NVDA", "F", "ZZZZZ"})
    @DisplayName("Over some minutes the price does change, so buys and sales differ")
    void changesOverMinutes(String ticker) {
        assertNotEquals(priceAt(ticker, NOON), priceAt(ticker, NOON.plusSeconds(120)));
    }

    @Test
    @DisplayName("The quote carries the instant of the clock")
    void quoteCarriesTheInstant() {
        var adapter = new DemoMarketStockPriceAdapter(Clock.fixed(NOON, ZoneOffset.UTC));
        assertEquals(NOON, adapter.fetchStockPrice(Ticker.of("AAPL")).time());
    }
}
