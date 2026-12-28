package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.CashManagementUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioLifecycleUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioStockOperationsUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.ReportingUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.TransactionUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.ValueHistoryUseCase;
import io.github.alfredorueda.hexastock.portfolio.domain.ConflictQuantityException;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.SellResult;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.ClosingValue;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException;
import io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * PortfolioRestController exposes portfolio management operations as REST endpoints.
 * 
 * <p>In hexagonal architecture terms, this is a <strong>primary adapter</strong> (driving adapter)
 * that adapts HTTP requests to calls on the application's primary ports. It provides a REST API
 * for interacting with the core application functionality.</p>
 * 
 * <p>This controller handles the following operations:</p>
 * <ul>
 *   <li>Portfolio creation and retrieval</li>
 *   <li>Cash deposits and withdrawals</li>
 *   <li>Stock purchases and sales</li>
 *   <li>Transaction history retrieval</li>
 * </ul>
 * 
 * <p>Every operation runs on behalf of the signed-in user. The controller only says who
 * that is; the use cases decide whether the portfolio is theirs.</p>
 * 
 * <p>It demonstrates the separation of concerns in hexagonal architecture by:
 * <ul>
 *   <li>Depending only on application ports (interfaces), not on their implementations</li>
 *   <li>Converting between API DTOs and domain objects</li>
 *   <li>Handling HTTP-specific concerns (status codes, headers, etc.)</li>
 * </ul>
 * </p>
 */
@RestController
@ApiResponse(responseCode = "401", description = "Sign in required",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
@RequestMapping("/api/portfolios")
public class PortfolioRestController {
    
    private final PortfolioLifecycleUseCase portfolioLifecycleUseCase;
    private final CashManagementUseCase cashManagementUseCase;
    private final ReportingUseCase reportingUseCase;
    private final PortfolioStockOperationsUseCase portfolioStockOperationsUseCase;
    private final TransactionUseCase transactionUseCase;
    private final ValueHistoryUseCase valueHistoryUseCase;

    /**
     * Constructs a new PortfolioRestController with the required application ports.
     * 
     * @param portfolioLifecycleUseCase Port for portfolio creation and retrieval
     * @param cashManagementUseCase Port for cash deposits and withdrawals
     * @param portfolioStockOperationsUseCase Port for stock operations
     * @param transactionUseCase Port for transaction history
     * @param reportingUseCase Port for holdings performance reporting
     * @param valueHistoryUseCase Port for the value of a portfolio day by day
     */
    public PortfolioRestController(PortfolioLifecycleUseCase portfolioLifecycleUseCase,
                                   CashManagementUseCase cashManagementUseCase,
                                   PortfolioStockOperationsUseCase portfolioStockOperationsUseCase,
                                   TransactionUseCase transactionUseCase, ReportingUseCase reportingUseCase,
                                   ValueHistoryUseCase valueHistoryUseCase) {
        this.portfolioLifecycleUseCase = portfolioLifecycleUseCase;
        this.cashManagementUseCase = cashManagementUseCase;
        this.portfolioStockOperationsUseCase = portfolioStockOperationsUseCase;
        this.transactionUseCase = transactionUseCase;
        this.reportingUseCase = reportingUseCase;
        this.valueHistoryUseCase = valueHistoryUseCase;
    }
    
    /**
     * Creates a new portfolio.
     * 
     * <p>POST /api/portfolios</p>
     * 
     * <p>Returns HTTP 201 Created with a Location header pointing to the newly
     * created resource at {@code /api/portfolios/{id}}.</p>
     * 
     * @param request DTO containing the name of the portfolio
     * @return The newly created portfolio representation with HTTP 201 Created status
     *         and Location header
     */
    @ApiResponse(responseCode = "400", description = "Invalid request",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<CreatePortfolioResponseDTO> createPortfolio(Principal principal, @RequestBody CreatePortfolioDTO request) {
        Portfolio portfolio = portfolioLifecycleUseCase.createPortfolio(userOf(principal), request.name());
        CreatePortfolioResponseDTO responseDTO = CreatePortfolioResponseDTO.from(portfolio);
        
        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(portfolio.getId().value())
                .toUri();
        
        return ResponseEntity.created(location).body(responseDTO);
    }
    
    /**
     * Retrieves a portfolio by its ID.
     * 
     * <p>GET /api/portfolios/{id}</p>
     * 
     * @param id The unique identifier of the portfolio
     * @return The requested portfolio with HTTP 200 OK status
     * @throws PortfolioNotFoundException if the user has no such portfolio
     */
    @ApiResponse(responseCode = "404", description = "Portfolio or holding not found",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "400", description = "A portfolio ID is required", content = @Content)
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<PortfolioResponseDTO> getPortfolio(Principal principal, @PathVariable String id) {
        Portfolio portfolio = portfolioLifecycleUseCase.getPortfolio(userOf(principal), PortfolioId.of(checkedId(id)));
        return ResponseEntity.ok(PortfolioResponseDTO.from(portfolio));
    }

    /**
     * Retrieves the portfolios of the signed-in user.
     *
     * <p>GET /api/portfolios</p>
     *
     * @return List of PortfolioResponseDTOs for the user's portfolios
     */
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<List<PortfolioResponseDTO>> getPortfolios(Principal principal) {
        List<Portfolio> portfolios = portfolioLifecycleUseCase.getPortfolios(userOf(principal));
        List<PortfolioResponseDTO> dtos = portfolios.stream()
            .map(PortfolioResponseDTO::from)
            .toList();
        return ResponseEntity.ok(dtos);
    }

    /**
     * Deposits funds into a portfolio.
     * 
     * <p>POST /api/portfolios/{id}/deposits</p>
     * 
     * @param id The ID of the portfolio to deposit into
     * @param request DTO containing the deposit amount
     * @return HTTP 200 OK with no content
     * @throws PortfolioNotFoundException if the user has no such portfolio
     * @throws io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException if the deposit amount is not positive
     */
    @ApiResponse(responseCode = "400", description = "An amount is required and must be positive",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Portfolio or holding not found",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Concurrent update",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/deposits")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> deposit(Principal principal, @PathVariable String id, @RequestBody DepositRequestDTO request) {
        cashManagementUseCase.deposit(userOf(principal), PortfolioId.of(checkedId(id)), requiredAmount(request.amount()));
        return ResponseEntity.ok().build();
    }

    /**
     * Withdraws funds from a portfolio.
     * 
     * <p>POST /api/portfolios/{id}/withdrawals</p>
     * 
     * @param id The ID of the portfolio to withdraw from
     * @param request DTO containing the withdrawal amount
     * @return HTTP 200 OK with no content
     * @throws PortfolioNotFoundException if the user has no such portfolio
     * @throws InvalidAmountException if the withdrawal amount is not positive
     * @throws io.github.alfredorueda.hexastock.portfolio.domain.InsufficientFundsException if there are insufficient funds
     */
    @ApiResponse(responseCode = "400", description = "An amount is required and must be positive",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Portfolio or holding not found",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Conflict with current state",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/withdrawals")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> withdraw(Principal principal, @PathVariable String id, @RequestBody WithdrawalRequestDTO request) {
        cashManagementUseCase.withdraw(userOf(principal), PortfolioId.of(checkedId(id)), requiredAmount(request.amount()));
        return ResponseEntity.ok().build();
    }
    
    /**
     * Buys shares of a stock for a portfolio.
     * 
     * <p>POST /api/portfolios/{id}/purchases</p>
     * 
     * <p>This endpoint:</p>
     * <ol>
     *   <li>Retrieves the current market price</li>
     *   <li>Executes the purchase if sufficient funds are available</li>
     *   <li>Updates the portfolio's holdings and balance</li>
     *   <li>Records the transaction</li>
     * </ol>
     * 
     * @param id The ID of the portfolio to buy stock for
     * @param request DTO containing the ticker symbol and quantity
     * @return HTTP 200 OK with no content
     * @throws PortfolioNotFoundException if the user has no such portfolio
     * @throws InvalidQuantityException if the quantity is not positive
     * @throws io.github.alfredorueda.hexastock.portfolio.domain.InsufficientFundsException if there are insufficient funds
     */
    @ApiResponse(responseCode = "400", description = "Invalid ticker, quantity or price",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Portfolio or holding not found",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Conflict with current state",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Market data unavailable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/purchases")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<Void> buyStock(Principal principal, @PathVariable String id, @RequestBody PurchaseDTO request) {
        portfolioStockOperationsUseCase.buyStock(userOf(principal), PortfolioId.of(checkedId(id)), Ticker.of(request.ticker()), ShareQuantity.positive(request.quantity()));
        return ResponseEntity.ok().build();
    }

    /**
     * Sells shares of a stock from a portfolio.
     * 
     * <p>POST /api/portfolios/{id}/sales</p>
     * 
     * <p>This endpoint:</p>
     * <ol>
     *   <li>Retrieves the current market price</li>
     *   <li>Applies FIFO accounting to determine which lots to sell from</li>
     *   <li>Calculates proceeds, cost basis, and profit/loss</li>
     *   <li>Updates the portfolio's holdings and balance</li>
     *   <li>Records the transaction</li>
     * </ol>
     * 
     * @param id The ID of the portfolio to sell stock from
     * @param request DTO containing the ticker symbol and quantity
     * @return The sale result information with HTTP 200 OK status
     * @throws PortfolioNotFoundException if the user has no such portfolio
     * @throws InvalidQuantityException if the quantity is not positive
     * @throws io.github.alfredorueda.hexastock.portfolio.domain.HoldingNotFoundException if the ticker is not found in holdings
     * @throws ConflictQuantityException if trying to sell more shares than owned
     */
    @ApiResponse(responseCode = "400", description = "Invalid ticker, quantity or price",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Portfolio or holding not found",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Conflict with current state",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Market data unavailable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/{id}/sales")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<SaleResponseDTO> sellStock(Principal principal, @PathVariable String id, @RequestBody SaleRequestDTO request) {
        String portfolioId = checkedId(id);
        SellResult result = portfolioStockOperationsUseCase.sellStock(userOf(principal), PortfolioId.of(portfolioId), Ticker.of(request.ticker()), ShareQuantity.positive(request.quantity()));
        return ResponseEntity.ok(new SaleResponseDTO(portfolioId, request.ticker(), request.quantity(), result));
    }

    /**
     * Retrieves transaction history for a portfolio.
     * 
     * <p>GET /api/portfolios/{id}/transactions?type=TYPE</p>
     * 
     * @param id The ID of the portfolio to get transactions for
     * @param type Accepted but not used yet: transactions of every type are returned
     * @return A list of transactions with HTTP 200 OK status
     * @throws PortfolioNotFoundException if the user has no such portfolio
     */
    @ApiResponse(responseCode = "404", description = "Portfolio or holding not found",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "400", description = "A portfolio ID is required", content = @Content)
    @GetMapping("/{id}/transactions")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<List<TransactionDTO>> getTransactions(
            Principal principal,
            @PathVariable String id,
            @RequestParam(required = false) String type
            ) {

        List<Transaction> transactions = transactionUseCase.getTransactions(
                userOf(principal),
                checkedId(id),
                Optional.ofNullable(type)
        );

        return ResponseEntity.ok(transactions.stream().map(TransactionDTO::from).toList());
    }

    @ApiResponse(responseCode = "404", description = "Portfolio or holding not found",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Market data unavailable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "400", description = "A portfolio ID is required", content = @Content)
    @GetMapping("/{id}/holdings")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<List<HoldingDTO>> getHoldings(Principal principal, @PathVariable String id) {

        List<HoldingDTO> lHoldings = reportingUseCase.getHoldingsPerformance(userOf(principal), checkedId(id)).stream()
                .map(hp -> new HoldingDTO(
                        hp.ticker(), hp.quantity(), hp.remaining(),
                        hp.averagePurchasePrice(), hp.currentPrice(),
                        hp.unrealizedGain(), hp.realizedGain()))
                .toList();

        return ResponseEntity.ok(lHoldings);
    }

    /**
     * Retrieves the value of a portfolio at the end of every day, oldest first.
     *
     * <p>GET /api/portfolios/{id}/value-history</p>
     *
     * @param id The ID of the portfolio
     * @return One value per day from the first transaction to yesterday, with HTTP 200 OK status
     * @throws PortfolioNotFoundException if the user has no such portfolio
     */
    @ApiResponse(responseCode = "404", description = "Portfolio or holding not found",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "501", description = "Historical prices unavailable for this provider",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Market data unavailable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "400", description = "A portfolio ID is required", content = @Content)
    @GetMapping("/{id}/value-history")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<List<ClosingValueDTO>> getValueHistory(Principal principal, @PathVariable String id) {
        List<ClosingValue> history = valueHistoryUseCase.getValueHistory(userOf(principal), PortfolioId.of(checkedId(id)));
        return ResponseEntity.ok(history.stream().map(ClosingValueDTO::from).toList());
    }

    /**
     * The signed-in user. The name of the principal is the subject of the access token,
     * which Spring Security has already checked. This adapter needs no Spring Security type.
     */
    private static UserId userOf(Principal principal) {
        return UserId.of(principal.getName());
    }

    private static String checkedId(String id) {
        if (id.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A portfolio ID is required");
        }
        // Both stores receive the same canonical spelling, including in the trade history.
        return id.matches("(?i)[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")
                ? id.toLowerCase(Locale.ROOT) : id;
    }

    private static Money requiredAmount(BigDecimal amount) {
        if (amount == null) {
            throw new InvalidAmountException("An amount is required");
        }
        return Money.of(amount);
    }
}
