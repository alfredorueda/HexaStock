package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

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
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException;
import io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.security.Principal;
import java.util.List;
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
    @GetMapping("/{id}")
    public ResponseEntity<PortfolioResponseDTO> getPortfolio(Principal principal, @PathVariable String id) {
        Portfolio portfolio = portfolioLifecycleUseCase.getPortfolio(userOf(principal), PortfolioId.of(id));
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
    @PostMapping("/{id}/deposits")
    public ResponseEntity<Void> deposit(Principal principal, @PathVariable String id, @RequestBody DepositRequestDTO request) {
        cashManagementUseCase.deposit(userOf(principal), PortfolioId.of(id), requiredAmount(request.amount()));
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
    @PostMapping("/{id}/withdrawals")
    public ResponseEntity<Void> withdraw(Principal principal, @PathVariable String id, @RequestBody WithdrawalRequestDTO request) {
        cashManagementUseCase.withdraw(userOf(principal), PortfolioId.of(id), requiredAmount(request.amount()));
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
    @PostMapping("/{id}/purchases")
    public ResponseEntity<Void> buyStock(Principal principal, @PathVariable String id, @RequestBody PurchaseDTO request) {
        portfolioStockOperationsUseCase.buyStock(userOf(principal), PortfolioId.of(id), Ticker.of(request.ticker()), ShareQuantity.positive(request.quantity()));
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
    @PostMapping("/{id}/sales")
    public ResponseEntity<SaleResponseDTO> sellStock(Principal principal, @PathVariable String id, @RequestBody SaleRequestDTO request) {
        SellResult result = portfolioStockOperationsUseCase.sellStock(userOf(principal), PortfolioId.of(id), Ticker.of(request.ticker()), ShareQuantity.positive(request.quantity()));
        return ResponseEntity.ok(new SaleResponseDTO(id, request.ticker(), request.quantity(), result));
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
    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TransactionDTO>> getTransactions(
            Principal principal,
            @PathVariable String id,
            @RequestParam(required = false) String type
            ) {

        List<Transaction> transactions = transactionUseCase.getTransactions(
                userOf(principal),
                id,
                Optional.ofNullable(type)
        );

        return ResponseEntity.ok(transactions.stream().map(TransactionDTO::from).toList());
    }

    @GetMapping("/{id}/holdings")
    public ResponseEntity<List<HoldingDTO>> getHoldings(Principal principal, @PathVariable String id) {

        List<HoldingDTO> lHoldings = reportingUseCase.getHoldingsPerformance(userOf(principal), id).stream()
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
    @GetMapping("/{id}/value-history")
    public ResponseEntity<List<ClosingValueDTO>> getValueHistory(Principal principal, @PathVariable String id) {
        List<ClosingValue> history = valueHistoryUseCase.getValueHistory(userOf(principal), PortfolioId.of(id));
        return ResponseEntity.ok(history.stream().map(ClosingValueDTO::from).toList());
    }

    /**
     * The signed-in user. The name of the principal is the subject of the access token,
     * which Spring Security has already checked. This adapter needs no Spring Security type.
     */
    private static UserId userOf(Principal principal) {
        return UserId.of(principal.getName());
    }

    private static Money requiredAmount(BigDecimal amount) {
        if (amount == null) {
            throw new InvalidAmountException("An amount is required");
        }
        return Money.of(amount);
    }
}
