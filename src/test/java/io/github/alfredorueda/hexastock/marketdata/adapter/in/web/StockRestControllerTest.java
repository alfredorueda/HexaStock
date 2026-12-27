package io.github.alfredorueda.hexastock.marketdata.adapter.in.web;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.WithApiSecurity;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetClosingPricesUseCase;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.InvalidPeriodException;
import io.github.alfredorueda.hexastock.marketdata.domain.PriceHistoryUnavailableException;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StockRestController.class)
@WithApiSecurity
@WithMockUser("user-alice")
@DisplayName("StockRestController – WebMvc slice tests")
class StockRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetStockPriceUseCase getStockPriceUseCase;

    @MockitoBean
    private GetClosingPricesUseCase getClosingPricesUseCase;

    @Test
    @SpecificationRef(value = "US-10.AC-1", level = TestLevel.INTEGRATION,
            feature = "get-stock-price.feature")
    @DisplayName("GET /api/stocks/{symbol} returns 200 OK with stock price data")
    void returns200WithStockPrice() throws Exception {
        Instant now = Instant.parse("2025-06-15T10:00:00Z");
        StockPrice stockPrice = StockPrice.of(Ticker.of("AAPL"), Price.of(175.50), now);
        when(getStockPriceUseCase.getPrice(Ticker.of("AAPL"))).thenReturn(stockPrice);

        mockMvc.perform(get("/api/stocks/{symbol}", "AAPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("AAPL"))
                .andExpect(jsonPath("$.price").value(175.50))
                .andExpect(jsonPath("$.currency").value("USD"));
    }

    @Test
    @DisplayName("GET /api/stocks/{symbol} returns 503 when external API fails")
    void returns503WhenExternalApiFails() throws Exception {
        when(getStockPriceUseCase.getPrice(any()))
                .thenThrow(new ExternalApiException("Finnhub is down"));

        mockMvc.perform(get("/api/stocks/{symbol}", "AAPL"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("External API Error"))
                .andExpect(jsonPath("$.status").value(503));
    }

    @Test
    @DisplayName("GET /api/stocks/{symbol} returns 400 for invalid ticker format")
    void returns400ForInvalidTicker() throws Exception {
        // Ticker.of("invalid") throws InvalidTickerException because it fails ^[A-Z]{1,5}$ regex
        mockMvc.perform(get("/api/stocks/{symbol}", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Ticker"))
                .andExpect(jsonPath("$.status").value(400));
    }

    private static final String CLOSING_PRICES = "/api/stocks/AAPL/closing-prices?from=2026-01-02&to=2026-01-05";

    @Test
    @DisplayName("GET closing-prices returns one price per trading day, oldest first")
    @SpecificationRef(value = "US-12.AC-1", level = TestLevel.INTEGRATION, feature = "get-closing-prices.feature")
    void returnsClosingPrices() throws Exception {
        LocalDate friday = LocalDate.of(2026, 1, 2);
        LocalDate monday = LocalDate.of(2026, 1, 5);
        when(getClosingPricesUseCase.getClosingPrices(Ticker.of("AAPL"), friday, monday))
                .thenReturn(new TreeMap<>(Map.of(monday, Price.of("176.25"), friday, Price.of("175.50"))));

        mockMvc.perform(get(CLOSING_PRICES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].date").value("2026-01-02"))
                .andExpect(jsonPath("$[0].price").value(175.50))
                .andExpect(jsonPath("$[1].date").value("2026-01-05"));
    }

    @Test
    @DisplayName("GET closing-prices returns 501 when the provider has no past prices")
    @SpecificationRef(value = "US-12.AC-4", level = TestLevel.INTEGRATION, feature = "get-closing-prices.feature")
    void returns501WithoutPriceHistory() throws Exception {
        when(getClosingPricesUseCase.getClosingPrices(any(), any(), any()))
                .thenThrow(new PriceHistoryUnavailableException());

        mockMvc.perform(get(CLOSING_PRICES))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.title").value("Price History Unavailable"));
    }

    @Test
    @DisplayName("GET closing-prices returns 400 for a period that makes no sense")
    @SpecificationRef(value = "US-12.AC-3", level = TestLevel.INTEGRATION, feature = "get-closing-prices.feature")
    void returns400ForInvalidPeriod() throws Exception {
        when(getClosingPricesUseCase.getClosingPrices(any(), any(), any()))
                .thenThrow(new InvalidPeriodException("The period ends before it starts"));

        mockMvc.perform(get(CLOSING_PRICES))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid Period"));
        mockMvc.perform(get("/api/stocks/AAPL/closing-prices?from=yesterday&to=2026-01-05"))
                .andExpect(status().isBadRequest());
    }
}
