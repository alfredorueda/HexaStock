package io.github.alfredorueda.hexastock.portfolio.web;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.application.CashManagementService;
import io.github.alfredorueda.hexastock.portfolio.application.CreatePortfolioResponse;
import io.github.alfredorueda.hexastock.portfolio.application.HoldingPerformanceResponse;
import io.github.alfredorueda.hexastock.portfolio.application.PortfolioLifecycleService;
import io.github.alfredorueda.hexastock.portfolio.application.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.application.PortfolioResponse;
import io.github.alfredorueda.hexastock.portfolio.application.PortfolioStockOperationsService;
import io.github.alfredorueda.hexastock.portfolio.application.ReportingService;
import io.github.alfredorueda.hexastock.portfolio.application.SaleResponse;
import io.github.alfredorueda.hexastock.portfolio.application.TransactionResponse;
import io.github.alfredorueda.hexastock.portfolio.application.TransactionService;
import io.github.alfredorueda.hexastock.portfolio.domain.ConflictQuantityException;
import io.github.alfredorueda.hexastock.portfolio.domain.HoldingNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.domain.InsufficientFundsException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Web slice tests for {@link PortfolioController}: only the web layer runs.
 *
 * <p>{@code @WebMvcTest} starts the controller, the JSON conversion and the
 * {@code @ControllerAdvice} exception handlers, but no services, database or price
 * provider. The services are Mockito mocks ({@code @MockitoBean}), so each test
 * decides what the service answers and checks the HTTP response: status code, JSON
 * fields and Problem Details.</p>
 *
 * <p>The full stack (with MySQL) is tested by the {@code *RestIntegrationTest}
 * classes in this package.</p>
 */
@WebMvcTest(PortfolioController.class)
@DisplayName("PortfolioController – WebMvc slice tests")
class PortfolioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PortfolioLifecycleService portfolioLifecycleService;
    @MockitoBean
    private CashManagementService cashManagementService;
    @MockitoBean
    private PortfolioStockOperationsService portfolioStockOperationsService;
    @MockitoBean
    private TransactionService transactionService;
    @MockitoBean
    private ReportingService reportingService;

    private static final String PORTFOLIO_ID = "p-1";
    private static final String OWNER = "Alice";
    private static final LocalDateTime NOW = LocalDateTime.of(2025, 6, 15, 10, 0);

    private PortfolioResponse samplePortfolio() {
        return new PortfolioResponse(PORTFOLIO_ID, OWNER, new BigDecimal("1000.00"), NOW);
    }

    // ── Create Portfolio ─────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/portfolios")
    class CreatePortfolio {

        @Test
        @SpecificationRef(value = "US-01.AC-1", level = TestLevel.INTEGRATION,
                feature = "create-portfolio.feature")
        @DisplayName("returns 201 Created with Location header and response body")
        void returns201WithLocationAndBody() throws Exception {
            CreatePortfolioResponse created =
                    new CreatePortfolioResponse(PORTFOLIO_ID, OWNER, new BigDecimal("0.00"), "USD");
            when(portfolioLifecycleService.createPortfolio(OWNER)).thenReturn(created);

            mockMvc.perform(post("/api/portfolios")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ownerName\":\"Alice\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", containsString("/api/portfolios/p-1")))
                    .andExpect(jsonPath("$.id").value(PORTFOLIO_ID))
                    .andExpect(jsonPath("$.ownerName").value(OWNER))
                    .andExpect(jsonPath("$.cashBalance").value(0.00))
                    .andExpect(jsonPath("$.currency").value("USD"));

            verify(portfolioLifecycleService).createPortfolio(OWNER);
        }
    }

    // ── Get Portfolio ────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/portfolios/{id}")
    class GetPortfolio {

        @Test
        @SpecificationRef(value = "US-02.AC-1", level = TestLevel.INTEGRATION,
                feature = "get-portfolio.feature")
        @DisplayName("returns 200 OK with portfolio data")
        void returns200WithPortfolioData() throws Exception {
            when(portfolioLifecycleService.getPortfolio(PORTFOLIO_ID))
                    .thenReturn(samplePortfolio());

            mockMvc.perform(get("/api/portfolios/{id}", PORTFOLIO_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(PORTFOLIO_ID))
                    .andExpect(jsonPath("$.ownerName").value(OWNER))
                    .andExpect(jsonPath("$.balance").value(1000.00));
        }

        @Test
        @SpecificationRef(value = "US-02.AC-2", level = TestLevel.INTEGRATION,
                feature = "get-portfolio.feature")
        @DisplayName("returns 404 when portfolio not found")
        void returns404WhenNotFound() throws Exception {
            when(portfolioLifecycleService.getPortfolio(any()))
                    .thenThrow(new PortfolioNotFoundException("unknown"));

            mockMvc.perform(get("/api/portfolios/{id}", "unknown"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.title").value("Portfolio Not Found"))
                    .andExpect(jsonPath("$.status").value(404));
        }
    }

    // ── List Portfolios ──────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/portfolios")
    class ListPortfolios {

        @Test
        @SpecificationRef(value = "US-03.AC-1", level = TestLevel.INTEGRATION,
                feature = "list-portfolios.feature")
        @DisplayName("returns 200 OK with list of portfolios")
        void returns200WithList() throws Exception {
            when(portfolioLifecycleService.getAllPortfolios())
                    .thenReturn(List.of(samplePortfolio()));

            mockMvc.perform(get("/api/portfolios"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].id").value(PORTFOLIO_ID));
        }

        @Test
        @SpecificationRef(value = "US-03.AC-2", level = TestLevel.INTEGRATION,
                feature = "list-portfolios.feature")
        @DisplayName("returns 200 OK with empty list when no portfolios exist")
        void returns200WithEmptyList() throws Exception {
            when(portfolioLifecycleService.getAllPortfolios()).thenReturn(List.of());

            mockMvc.perform(get("/api/portfolios"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    // ── Deposit ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/portfolios/{id}/deposits")
    class Deposit {

        @Test
        @SpecificationRef(value = "US-04.AC-1", level = TestLevel.INTEGRATION,
                feature = "deposit-funds.feature")
        @DisplayName("returns 200 OK on successful deposit")
        void returns200OnSuccess() throws Exception {
            mockMvc.perform(post("/api/portfolios/{id}/deposits", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":500.00}"))
                    .andExpect(status().isOk());

            verify(cashManagementService).deposit(
                    PORTFOLIO_ID,
                    Money.of(new BigDecimal("500.00")));
        }

        @Test
        @SpecificationRef(value = "US-04.AC-4", level = TestLevel.INTEGRATION,
                feature = "deposit-funds.feature")
        @DisplayName("returns 404 when portfolio not found")
        void returns404WhenNotFound() throws Exception {
            doThrow(new PortfolioNotFoundException(PORTFOLIO_ID))
                    .when(cashManagementService).deposit(any(), any());

            mockMvc.perform(post("/api/portfolios/{id}/deposits", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":500.00}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.title").value("Portfolio Not Found"));
        }

        @Test
        @DisplayName("ignores extra content after the JSON body, as with Jackson 2")
        void ignoresContentAfterTheBody() throws Exception {
            // Jackson 3 rejects this by default; application.properties keeps the old behaviour.
            mockMvc.perform(post("/api/portfolios/{id}/deposits", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":500.00} {\"amount\":1}"))
                    .andExpect(status().isOk());

            verify(cashManagementService).deposit(
                    PORTFOLIO_ID,
                    Money.of(new BigDecimal("500.00")));
        }
    }

    // ── Withdrawal ───────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/portfolios/{id}/withdrawals")
    class Withdrawal {

        @Test
        @SpecificationRef(value = "US-05.AC-1", level = TestLevel.INTEGRATION,
                feature = "withdraw-funds.feature")
        @DisplayName("returns 200 OK on successful withdrawal")
        void returns200OnSuccess() throws Exception {
            mockMvc.perform(post("/api/portfolios/{id}/withdrawals", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":200.00}"))
                    .andExpect(status().isOk());

            verify(cashManagementService).withdraw(
                    PORTFOLIO_ID,
                    Money.of(new BigDecimal("200.00")));
        }

        @Test
        @SpecificationRef(value = "US-05.AC-6", level = TestLevel.INTEGRATION,
                feature = "withdraw-funds.feature")
        @DisplayName("returns 409 when insufficient funds")
        void returns409WhenInsufficientFunds() throws Exception {
            doThrow(new InsufficientFundsException("Not enough cash"))
                    .when(cashManagementService).withdraw(any(), any());

            mockMvc.perform(post("/api/portfolios/{id}/withdrawals", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":9999.00}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.title").value("Insufficient Funds"));
        }
    }

    // ── Buy Stock ────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/portfolios/{id}/purchases")
    class BuyStock {

        @Test
        @SpecificationRef(value = "US-06.AC-1", level = TestLevel.INTEGRATION,
                feature = "buy-stocks.feature")
        @DisplayName("returns 200 OK on successful purchase")
        void returns200OnSuccess() throws Exception {
            mockMvc.perform(post("/api/portfolios/{id}/purchases", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ticker\":\"AAPL\",\"quantity\":10}"))
                    .andExpect(status().isOk());

            verify(portfolioStockOperationsService).buyStock(
                    PORTFOLIO_ID,
                    Ticker.of("AAPL"),
                    ShareQuantity.positive(10));
        }

        @Test
        @SpecificationRef(value = "US-06.AC-8", level = TestLevel.INTEGRATION,
                feature = "buy-stocks.feature")
        @DisplayName("returns 409 when insufficient funds for purchase")
        void returns409WhenInsufficientFunds() throws Exception {
            doThrow(new InsufficientFundsException("Not enough cash for purchase"))
                    .when(portfolioStockOperationsService).buyStock(any(), any(), any());

            mockMvc.perform(post("/api/portfolios/{id}/purchases", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ticker\":\"AAPL\",\"quantity\":10}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.title").value("Insufficient Funds"));
        }

        @Test
        @DisplayName("returns 400 Invalid Quantity when the quantity is missing")
        void returns400WhenQuantityIsMissing() throws Exception {
            mockMvc.perform(post("/api/portfolios/{id}/purchases", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ticker\":\"AAPL\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Invalid Quantity"));

            verifyNoInteractions(portfolioStockOperationsService);
        }
    }

    // ── Sell Stock ───────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/portfolios/{id}/sales")
    class SellStock {

        @Test
        @SpecificationRef(value = "US-07.FIFO-1", level = TestLevel.INTEGRATION,
                feature = "sell-stocks.feature")
        @DisplayName("returns 200 OK with sale response on successful sale")
        void returns200WithSaleResponse() throws Exception {
            // In this branch the service builds the response, so the stub only answers
            // when the controller passes the id, ticker and quantity of the request.
            SaleResponse sale = new SaleResponse(PORTFOLIO_ID, "AAPL", 10,
                    new BigDecimal("1500.00"), new BigDecimal("1000.00"), new BigDecimal("500.00"));
            when(portfolioStockOperationsService.sellStock(
                    PORTFOLIO_ID, Ticker.of("AAPL"), ShareQuantity.positive(10)))
                    .thenReturn(sale);

            mockMvc.perform(post("/api/portfolios/{id}/sales", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ticker\":\"AAPL\",\"quantity\":10}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.portfolioId").value(PORTFOLIO_ID))
                    .andExpect(jsonPath("$.ticker").value("AAPL"))
                    .andExpect(jsonPath("$.quantity").value(10))
                    .andExpect(jsonPath("$.proceeds").value(1500.00))
                    .andExpect(jsonPath("$.costBasis").value(1000.00))
                    .andExpect(jsonPath("$.profit").value(500.00));
        }

        @Test
        @DisplayName("returns 409 when selling more shares than owned")
        void returns409WhenConflictQuantity() throws Exception {
            doThrow(new ConflictQuantityException("Cannot sell more than owned"))
                    .when(portfolioStockOperationsService).sellStock(any(), any(), any());

            mockMvc.perform(post("/api/portfolios/{id}/sales", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ticker\":\"AAPL\",\"quantity\":999}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.title").value("Conflict Quantity"));
        }

        @Test
        @DisplayName("returns 404 when holding not found for sale")
        void returns404WhenHoldingNotFound() throws Exception {
            doThrow(new HoldingNotFoundException("AAPL"))
                    .when(portfolioStockOperationsService).sellStock(any(), any(), any());

            mockMvc.perform(post("/api/portfolios/{id}/sales", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ticker\":\"AAPL\",\"quantity\":5}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.title").value("Holding Not Found"));
        }
    }

    // ── Transaction History ──────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/portfolios/{id}/transactions")
    class TransactionHistory {

        @Test
        @SpecificationRef(value = "US-08.AC-1", level = TestLevel.INTEGRATION,
                feature = "get-transaction-history.feature")
        @DisplayName("returns 200 OK with list of transactions")
        void returns200WithTransactions() throws Exception {
            TransactionResponse tx = new TransactionResponse(
                    "tx-1", PORTFOLIO_ID, "DEPOSIT", null, 0, null,
                    new BigDecimal("500.00"), new BigDecimal("0.00"), NOW);
            when(transactionService.getTransactions(eq(PORTFOLIO_ID), any()))
                    .thenReturn(List.of(tx));

            mockMvc.perform(get("/api/portfolios/{id}/transactions", PORTFOLIO_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].id").value("tx-1"))
                    .andExpect(jsonPath("$[0].portfolioId").value(PORTFOLIO_ID))
                    .andExpect(jsonPath("$[0].type").value("DEPOSIT"))
                    .andExpect(jsonPath("$[0].totalAmount").value(500.00));
        }

        @Test
        @DisplayName("passes type filter parameter to the service")
        void passesTypeFilter() throws Exception {
            when(transactionService.getTransactions(PORTFOLIO_ID, Optional.of("DEPOSIT")))
                    .thenReturn(List.of());

            mockMvc.perform(get("/api/portfolios/{id}/transactions", PORTFOLIO_ID)
                            .param("type", "DEPOSIT"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));

            verify(transactionService).getTransactions(PORTFOLIO_ID, Optional.of("DEPOSIT"));
        }
    }

    // ── Holdings Performance ─────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/portfolios/{id}/holdings")
    class HoldingsPerformance {

        @Test
        @SpecificationRef(value = "US-09.AC-1", level = TestLevel.INTEGRATION,
                feature = "get-holdings-performance.feature")
        @DisplayName("returns 200 OK with holdings performance data")
        void returns200WithHoldings() throws Exception {
            HoldingPerformanceResponse hp = new HoldingPerformanceResponse(
                    "AAPL",
                    new BigDecimal("10"),
                    new BigDecimal("10"),
                    new BigDecimal("150.00"),
                    new BigDecimal("175.00"),
                    new BigDecimal("250.00"),
                    new BigDecimal("0.00"));
            when(reportingService.getHoldingsPerformance(PORTFOLIO_ID))
                    .thenReturn(List.of(hp));

            mockMvc.perform(get("/api/portfolios/{id}/holdings", PORTFOLIO_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].ticker").value("AAPL"))
                    .andExpect(jsonPath("$[0].currentPrice").value(175.00))
                    .andExpect(jsonPath("$[0].unrealizedGain").value(250.00));
        }
    }

    @Test
    void exhaustedWriteConflictReturns409() throws Exception {
        doThrow(new OptimisticLockingFailureException("conflict"))
                .when(cashManagementService).deposit(any(), any());
        mockMvc.perform(post("/api/portfolios/{id}/deposits", PORTFOLIO_ID)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":10}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Concurrent Update"))
                // Spring uses this handler for every controller, so the text names no portfolio.
                .andExpect(jsonPath("$.detail").value("Another request changed the same data. Load it again and try again."));
    }
}
