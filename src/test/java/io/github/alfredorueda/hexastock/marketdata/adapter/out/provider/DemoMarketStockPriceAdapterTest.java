package io.github.alfredorueda.hexastock.marketdata.adapter.out.provider;

import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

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
    @DisplayName("Within fifteen seconds a price moves by less than 0.2 %")
    void movesSmoothly(String ticker) {
        for (int second = 0; second < 900; second += 15) {
            double before = priceAt(ticker, NOON.plusSeconds(second));
            double after = priceAt(ticker, NOON.plusSeconds(second + 15));
            assertTrue(Math.abs(after / before - 1) < 0.002,
                    ticker + " jumped from " + before + " to " + after);
        }
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"AAPL", "KO", "NVDA", "F", "ZZZZZ"})
    @DisplayName("Over some minutes the price does change, so buys and sales differ")
    void changesOverMinutes(String ticker) {
        assertNotEquals(priceAt(ticker, NOON), priceAt(ticker, NOON.plusSeconds(600)));
    }

    @Test
    @DisplayName("The quote carries the instant of the clock")
    void quoteCarriesTheInstant() {
        var adapter = new DemoMarketStockPriceAdapter(Clock.fixed(NOON, ZoneOffset.UTC));
        assertEquals(NOON, adapter.fetchStockPrice(Ticker.of("AAPL")).time());
    }

    @Test
    @DisplayName("The closing price of a day is the price at 21:00 UTC, from Monday to Friday")
    void closesOnWeekdays() {
        var adapter = new DemoMarketStockPriceAdapter(Clock.fixed(NOON, ZoneOffset.UTC));
        var friday = LocalDate.of(2026, 1, 2);

        var closes = adapter.fetchClosingPrices(Ticker.of("AAPL"), friday, friday.plusDays(4));

        assertEquals(List.of(friday, friday.plusDays(3), friday.plusDays(4)), List.copyOf(closes.keySet()));
        assertEquals(priceAt("AAPL", Instant.parse("2026-01-02T21:00:00Z")),
                closes.get(friday).value().doubleValue());
    }

    @Test
    @DisplayName("A day that has not closed has no closing price")
    void theFutureIsUnknown() {
        var adapter = new DemoMarketStockPriceAdapter(Clock.fixed(NOON, ZoneOffset.UTC));
        var today = LocalDate.of(2026, 1, 15);

        var closes = adapter.fetchClosingPrices(Ticker.of("AAPL"), today.minusDays(1), today.plusDays(30));

        assertEquals(List.of(today.minusDays(1)), List.copyOf(closes.keySet()));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"AAPL", "KO", "NVDA", "F", "ZZZZZ"})
    @DisplayName("From one close to the next a price moves, but by less than 8 %")
    void believableDays(String ticker) {
        var adapter = new DemoMarketStockPriceAdapter(Clock.fixed(NOON, ZoneOffset.UTC));
        var today = LocalDate.of(2026, 1, 15);
        var prices = adapter.fetchClosingPrices(Ticker.of(ticker), today.minusYears(1), today).values()
                .stream().map(price -> price.value().doubleValue()).toList();

        assertTrue(Set.copyOf(prices).size() > prices.size() / 3, ticker + " hardly moves");
        for (int i = 1; i < prices.size(); i++) {
            double change = Math.abs(prices.get(i) / prices.get(i - 1) - 1);
            assertTrue(change < 0.08, ticker + " jumped " + change);
        }
    }
}
