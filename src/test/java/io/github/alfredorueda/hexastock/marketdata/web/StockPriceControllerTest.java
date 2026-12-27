package io.github.alfredorueda.hexastock.marketdata.web;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.marketdata.application.StockPriceService;
import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web slice tests for {@link StockPriceController}: the controller and the exception
 * handlers run, {@link StockPriceService} is a Mockito mock.
 */
@WebMvcTest(StockPriceController.class)
@DisplayName("StockPriceController – WebMvc slice tests")
class StockPriceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StockPriceService stockPriceService;

    @Test
    @SpecificationRef(value = "US-10.AC-1", level = TestLevel.INTEGRATION,
            feature = "get-stock-price.feature")
    @DisplayName("GET /api/stocks/{symbol} returns 200 OK with stock price data")
    void returns200WithStockPrice() throws Exception {
        Instant now = Instant.parse("2025-06-15T10:00:00Z");
        StockPrice stockPrice = StockPrice.of(Ticker.of("AAPL"), Price.of(175.50), now);
        when(stockPriceService.getPrice(Ticker.of("AAPL"))).thenReturn(stockPrice);

        mockMvc.perform(get("/api/stocks/{symbol}", "AAPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.symbol").value("AAPL"))
                .andExpect(jsonPath("$.price").value(175.50))
                .andExpect(jsonPath("$.currency").value("USD"));
    }

    @Test
    @DisplayName("GET /api/stocks/{symbol} returns 503 when external API fails")
    void returns503WhenExternalApiFails() throws Exception {
        when(stockPriceService.getPrice(any()))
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
}
