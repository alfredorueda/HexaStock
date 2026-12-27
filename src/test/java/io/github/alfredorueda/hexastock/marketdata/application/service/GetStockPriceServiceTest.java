package io.github.alfredorueda.hexastock.marketdata.application.service;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.marketdata.application.port.out.StockPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import org.junit.jupiter.api.*;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link GetStockPriceService}.
 *
 * <p>The outgoing port ({@link StockPriceProviderPort}) is mocked.
 * This service is a thin delegation layer; tests verify correct pass-through
 * and exception propagation.</p>
 */
@Tag("fast")
@DisplayName("GetStockPriceService")
class GetStockPriceServiceTest {

    private StockPriceProviderPort stockPriceProviderPort;
    private GetStockPriceService service;

    private static final Ticker AAPL = Ticker.of("AAPL");

    @BeforeEach
    void setUp() {
        stockPriceProviderPort = mock(StockPriceProviderPort.class);
        service = new GetStockPriceService(stockPriceProviderPort);
    }

    @Test
    @DisplayName("should delegate to StockPriceProviderPort and return result")
    @SpecificationRef(value = "US-10.AC-1", level = TestLevel.DOMAIN,
            feature = "get-stock-price.feature")
    void delegatesToPortAndReturnsPrice() {
        StockPrice expected = new StockPrice(AAPL, Price.of("150.00"), Instant.now());
        when(stockPriceProviderPort.fetchStockPrice(AAPL)).thenReturn(expected);

        StockPrice result = service.getPrice(AAPL);

        assertSame(expected, result);
        verify(stockPriceProviderPort).fetchStockPrice(AAPL);
    }

    @Test
    @DisplayName("should propagate exception from port")
    void propagatesException() {
        when(stockPriceProviderPort.fetchStockPrice(AAPL))
                .thenThrow(new RuntimeException("Provider unavailable"));

        assertThrows(RuntimeException.class, () -> service.getPrice(AAPL));
    }

    @Test
    @DisplayName("should ask the provider port once per ticker of a set")
    void quotesEachTickerOfASetThroughTheSingleTickerPortMethod() {
        Ticker msft = Ticker.of("MSFT");
        StockPrice aapl = new StockPrice(AAPL, Price.of("150.00"), Instant.now());
        StockPrice microsoft = new StockPrice(msft, Price.of("300.00"), Instant.now());
        when(stockPriceProviderPort.fetchStockPrice(AAPL)).thenReturn(aapl);
        when(stockPriceProviderPort.fetchStockPrice(msft)).thenReturn(microsoft);

        Map<Ticker, StockPrice> result = service.getPrices(Set.of(AAPL, msft));

        assertEquals(Map.of(AAPL, aapl, msft, microsoft), result);
        verify(stockPriceProviderPort).fetchStockPrice(AAPL);
        verify(stockPriceProviderPort).fetchStockPrice(msft);
        verifyNoMoreInteractions(stockPriceProviderPort);
    }

    @Test
    @DisplayName("should propagate a provider failure for any ticker of a set")
    void propagatesFailureForAnyTickerOfASet() {
        Ticker msft = Ticker.of("MSFT");
        when(stockPriceProviderPort.fetchStockPrice(AAPL))
                .thenReturn(new StockPrice(AAPL, Price.of("150.00"), Instant.now()));
        when(stockPriceProviderPort.fetchStockPrice(msft))
                .thenThrow(new RuntimeException("Provider unavailable"));

        Set<Ticker> tickers = Set.of(AAPL, msft);
        assertThrows(RuntimeException.class, () -> service.getPrices(tickers));
    }
}
