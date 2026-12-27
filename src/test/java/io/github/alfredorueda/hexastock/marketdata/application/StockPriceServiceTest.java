package io.github.alfredorueda.hexastock.marketdata.application;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.marketdata.infrastructure.StockPriceProvider;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link StockPriceService}.
 *
 * <p>The {@link StockPriceProvider} is mocked. The service is a thin layer over the
 * provider; the tests check that it passes requests and errors through, and that a
 * set of tickers is quoted one ticker at a time (so a caching provider sees every
 * lookup).</p>
 */
@Tag("fast")
@DisplayName("StockPriceService")
class StockPriceServiceTest {

    private StockPriceProvider stockPriceProvider;
    private StockPriceService service;

    private static final Ticker AAPL = Ticker.of("AAPL");

    @BeforeEach
    void setUp() {
        stockPriceProvider = mock(StockPriceProvider.class);
        service = new StockPriceService(stockPriceProvider);
    }

    @Test
    @DisplayName("should delegate to the StockPriceProvider and return result")
    @SpecificationRef(value = "US-10.AC-1", level = TestLevel.DOMAIN,
            feature = "get-stock-price.feature")
    void delegatesToProviderAndReturnsPrice() {
        StockPrice expected = new StockPrice(AAPL, Price.of("150.00"), Instant.now());
        when(stockPriceProvider.fetchStockPrice(AAPL)).thenReturn(expected);

        StockPrice result = service.getPrice(AAPL);

        assertSame(expected, result);
        verify(stockPriceProvider).fetchStockPrice(AAPL);
    }

    @Test
    @DisplayName("should propagate exception from the provider")
    void propagatesException() {
        when(stockPriceProvider.fetchStockPrice(AAPL))
                .thenThrow(new RuntimeException("Provider unavailable"));

        assertThrows(RuntimeException.class, () -> service.getPrice(AAPL));
    }

    @Test
    @DisplayName("should ask the provider once per ticker of a set")
    void quotesEachTickerOfASetThroughTheSingleTickerProviderMethod() {
        Ticker msft = Ticker.of("MSFT");
        StockPrice aapl = new StockPrice(AAPL, Price.of("150.00"), Instant.now());
        StockPrice microsoft = new StockPrice(msft, Price.of("300.00"), Instant.now());
        when(stockPriceProvider.fetchStockPrice(AAPL)).thenReturn(aapl);
        when(stockPriceProvider.fetchStockPrice(msft)).thenReturn(microsoft);

        Map<Ticker, StockPrice> result = service.getPrices(Set.of(AAPL, msft));

        assertEquals(Map.of(AAPL, aapl, msft, microsoft), result);
        verify(stockPriceProvider).fetchStockPrice(AAPL);
        verify(stockPriceProvider).fetchStockPrice(msft);
        verifyNoMoreInteractions(stockPriceProvider);
    }

    @Test
    @DisplayName("should propagate a provider failure for any ticker of a set")
    void propagatesFailureForAnyTickerOfASet() {
        Ticker msft = Ticker.of("MSFT");
        when(stockPriceProvider.fetchStockPrice(AAPL))
                .thenReturn(new StockPrice(AAPL, Price.of("150.00"), Instant.now()));
        when(stockPriceProvider.fetchStockPrice(msft))
                .thenThrow(new RuntimeException("Provider unavailable"));

        Set<Ticker> tickers = Set.of(AAPL, msft);
        assertThrows(RuntimeException.class, () -> service.getPrices(tickers));
    }
}
