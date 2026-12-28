package io.github.alfredorueda.hexastock.portfolio.web;

import io.github.alfredorueda.hexastock.portfolio.application.CashManagementService;
import io.github.alfredorueda.hexastock.portfolio.application.CreatePortfolioResponse;
import io.github.alfredorueda.hexastock.portfolio.application.HoldingPerformanceResponse;
import io.github.alfredorueda.hexastock.portfolio.application.PortfolioLifecycleService;
import io.github.alfredorueda.hexastock.portfolio.application.PortfolioResponse;
import io.github.alfredorueda.hexastock.portfolio.application.PortfolioStockOperationsService;
import io.github.alfredorueda.hexastock.portfolio.application.ReportingService;
import io.github.alfredorueda.hexastock.portfolio.application.SaleResponse;
import io.github.alfredorueda.hexastock.portfolio.application.TransactionResponse;
import io.github.alfredorueda.hexastock.portfolio.application.TransactionService;
import io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * REST endpoints of the portfolio feature, under {@code /api/portfolios}.
 *
 * <p>The controller only deals with HTTP: it reads the request, turns its values into
 * domain value objects ({@link Money}, {@link Ticker}, {@link ShareQuantity}), calls one
 * service and returns the response with the right status code.</p>
 *
 * <p>Some values are checked here, before any service runs: a badly formed ticker
 * ({@link Ticker#of(String)}) or a quantity that is not positive
 * ({@link ShareQuantity#positive(int)}) answers {@code 400 Bad Request}. The rule that a
 * deposit or a withdrawal must be positive is different: it is a business rule of the
 * {@code Portfolio} entity, so it is checked inside the service, after the portfolio has
 * been loaded. It also answers {@code 400}, but an unknown portfolio answers {@code 404}
 * first.</p>
 *
 * <p>Errors become RFC 7807 Problem Details in {@link PortfolioExceptionHandler} and the
 * other {@code @ControllerAdvice} classes.</p>
 */
@RestController
@RequestMapping("/api/portfolios")
public class PortfolioController {

    private final PortfolioLifecycleService portfolioLifecycleService;
    private final CashManagementService cashManagementService;
    private final PortfolioStockOperationsService stockOperationsService;
    private final TransactionService transactionService;
    private final ReportingService reportingService;

    public PortfolioController(PortfolioLifecycleService portfolioLifecycleService,
                               CashManagementService cashManagementService,
                               PortfolioStockOperationsService stockOperationsService,
                               TransactionService transactionService,
                               ReportingService reportingService) {
        this.portfolioLifecycleService = portfolioLifecycleService;
        this.cashManagementService = cashManagementService;
        this.stockOperationsService = stockOperationsService;
        this.transactionService = transactionService;
        this.reportingService = reportingService;
    }

    /**
     * {@code POST /api/portfolios}: 201 Created, with a {@code Location} header that
     * points to the new portfolio.
     */
    @PostMapping
    public ResponseEntity<CreatePortfolioResponse> createPortfolio(@RequestBody CreatePortfolioRequest request) {
        CreatePortfolioResponse created = portfolioLifecycleService.createPortfolio(request.ownerName());

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    /** {@code GET /api/portfolios/{id}}: 200, or 404 if there is no such portfolio. */
    @GetMapping("/{id}")
    public ResponseEntity<PortfolioResponse> getPortfolio(@PathVariable String id) {
        return ResponseEntity.ok(portfolioLifecycleService.getPortfolio(checkedId(id)));
    }

    /** {@code GET /api/portfolios}: every portfolio. */
    @GetMapping
    public ResponseEntity<List<PortfolioResponse>> getAllPortfolios() {
        return ResponseEntity.ok(portfolioLifecycleService.getAllPortfolios());
    }

    /** {@code POST /api/portfolios/{id}/deposits}: 200 with an empty body. */
    @PostMapping("/{id}/deposits")
    public ResponseEntity<Void> deposit(@PathVariable String id, @RequestBody DepositRequest request) {
        cashManagementService.deposit(checkedId(id), requiredAmount(request.amount()));
        return ResponseEntity.ok().build();
    }

    /** {@code POST /api/portfolios/{id}/withdrawals}: 200 with an empty body. */
    @PostMapping("/{id}/withdrawals")
    public ResponseEntity<Void> withdraw(@PathVariable String id, @RequestBody WithdrawalRequest request) {
        cashManagementService.withdraw(checkedId(id), requiredAmount(request.amount()));
        return ResponseEntity.ok().build();
    }

    /** {@code POST /api/portfolios/{id}/purchases}: buys at the current price; 200 with an empty body. */
    @PostMapping("/{id}/purchases")
    public ResponseEntity<Void> buyStock(@PathVariable String id, @RequestBody PurchaseRequest request) {
        stockOperationsService.buyStock(checkedId(id), Ticker.of(request.ticker()), ShareQuantity.positive(request.quantity()));
        return ResponseEntity.ok().build();
    }

    /** {@code POST /api/portfolios/{id}/sales}: sells at the current price (FIFO); 200 with the result. */
    @PostMapping("/{id}/sales")
    public ResponseEntity<SaleResponse> sellStock(@PathVariable String id, @RequestBody SaleRequest request) {
        SaleResponse sale = stockOperationsService.sellStock(
                checkedId(id), Ticker.of(request.ticker()), ShareQuantity.positive(request.quantity()));
        return ResponseEntity.ok(sale);
    }

    /**
     * {@code GET /api/portfolios/{id}/transactions?type=...}: the history.
     * The {@code type} filter is accepted but not applied yet.
     */
    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TransactionResponse>> getTransactions(
            @PathVariable String id,
            @RequestParam(required = false) String type) {
        return ResponseEntity.ok(transactionService.getTransactions(checkedId(id), Optional.ofNullable(type)));
    }

    /** {@code GET /api/portfolios/{id}/holdings}: the holdings performance report. */
    @GetMapping("/{id}/holdings")
    public ResponseEntity<List<HoldingPerformanceResponse>> getHoldings(@PathVariable String id) {
        return ResponseEntity.ok(reportingService.getHoldingsPerformance(checkedId(id)));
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
