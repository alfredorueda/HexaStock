package io.github.alfredorueda.hexastock.marketdata.web;

import io.github.alfredorueda.hexastock.marketdata.application.StockPriceResponse;
import io.github.alfredorueda.hexastock.marketdata.application.StockPriceService;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for current stock prices: {@code GET /api/stocks/{symbol}}.
 *
 * <p>An invalid symbol answers {@code 400 Invalid Ticker}; a provider failure answers
 * {@code 503 External API Error}.</p>
 */
@RestController
@RequestMapping("/api/stocks")
public class StockPriceController {

    private final StockPriceService stockPriceService;

    public StockPriceController(StockPriceService stockPriceService) {
        this.stockPriceService = stockPriceService;
    }

    @GetMapping("/{symbol}")
    public StockPriceResponse getStockPrice(@PathVariable String symbol) {
        return StockPriceResponse.from(stockPriceService.getPrice(Ticker.of(symbol)));
    }
}
