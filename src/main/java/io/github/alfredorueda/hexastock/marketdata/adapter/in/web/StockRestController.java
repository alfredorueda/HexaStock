package io.github.alfredorueda.hexastock.marketdata.adapter.in.web;

import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetClosingPricesUseCase;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.time.LocalDate;
import java.util.List;

/**
 * StockRestController exposes stock price retrieval operations as REST endpoints.
 * 
 * <p>In hexagonal architecture terms, this is a <strong>primary adapter</strong> (driving adapter)
 * that adapts HTTP requests to calls on the application's primary ports. It provides a REST API
 * for retrieving stock price information.</p>
 * 
 * <p>This controller demonstrates the separation of concerns in hexagonal architecture by:</p>
 * <ul>
 *   <li>Depending only on use case ports, not on their implementations</li>
 *   <li>Converting between domain models and DTOs for the API response</li>
 *   <li>Handling HTTP-specific concerns</li>
 * </ul>
 */
@RestController
@ApiResponse(responseCode = "401", description = "Sign in required",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@RequestMapping("/api/stocks")
public class StockRestController {

    /**
     * Port for retrieving stock price information.
     */
    private final GetStockPriceUseCase getStockPriceUseCase;

    /**
     * Port for retrieving the prices of past days.
     */
    private final GetClosingPricesUseCase getClosingPricesUseCase;

    /**
     * Constructs a new StockRestController with the required application ports.
     * 
     * @param getStockPriceUseCase The port for retrieving stock prices
     * @param getClosingPricesUseCase The port for retrieving the prices of past days
     */
    public StockRestController(GetStockPriceUseCase getStockPriceUseCase,
                               GetClosingPricesUseCase getClosingPricesUseCase) {
        this.getStockPriceUseCase = getStockPriceUseCase;
        this.getClosingPricesUseCase = getClosingPricesUseCase;
    }

    /**
     * Retrieves the current price for a stock by its ticker symbol.
     * 
     * <p>GET /api/stocks/{symbol}</p>
     * 
     * <p>This endpoint:
     * <ol>
     *   <li>Converts the symbol path variable to a domain Ticker object</li>
     *   <li>Retrieves the current price through the GetStockPriceUseCase port</li>
     *   <li>Converts the domain StockPrice to a DTO for the API response</li>
     * </ol>
     * </p>
     * 
     * @param symbol The ticker symbol of the stock (e.g., "AAPL", "MSFT")
     * @return A DTO containing the current price information
     * @throws io.github.alfredorueda.hexastock.shared.domain.InvalidTickerException if the ticker symbol is invalid
     * @throws io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException if the price cannot be retrieved
     */
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Market data unavailable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{symbol}")
    @ResponseStatus(HttpStatus.OK)
    public StockPriceDTO getStockPrice(@PathVariable String symbol) {
        StockPrice sp = getStockPriceUseCase.getPrice(Ticker.of(symbol));
        return StockPriceDTO.fromDomainModel(sp);
    }

    /**
     * Retrieves the closing prices of a stock, oldest first.
     *
     * <p>GET /api/stocks/{symbol}/closing-prices?from=2026-01-01&amp;to=2026-03-31</p>
     *
     * <p>Days without trading are missing. The first price is the last one on or before
     * {@code from}, so there is a price for every day of the period.</p>
     *
     * @param symbol The ticker symbol of the stock
     * @param from First day, included
     * @param to Last day, included
     */
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "501", description = "Historical prices unavailable for this provider",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Market data unavailable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{symbol}/closing-prices")
    @ResponseStatus(HttpStatus.OK)
    public List<ClosingPriceDTO> getClosingPrices(@PathVariable String symbol,
                                                  @RequestParam LocalDate from,
                                                  @RequestParam LocalDate to) {
        return getClosingPricesUseCase.getClosingPrices(Ticker.of(symbol), from, to).entrySet().stream()
                .map(close -> new ClosingPriceDTO(close.getKey(), close.getValue().value()))
                .toList();
    }
}
