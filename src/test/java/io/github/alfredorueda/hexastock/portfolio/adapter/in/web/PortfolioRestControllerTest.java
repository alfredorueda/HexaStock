package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.WithApiSecurity;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.CashManagementUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioLifecycleUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioStockOperationsUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.ReportingUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.TransactionUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.ValueHistoryUseCase;
import io.github.alfredorueda.hexastock.portfolio.domain.ConflictQuantityException;
import io.github.alfredorueda.hexastock.portfolio.domain.HoldingNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.domain.InsufficientFundsException;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.SellResult;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.ClosingValue;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.HoldingPerformance;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.DepositTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.SaleTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.TransactionId;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PortfolioRestController.class)
@WithApiSecurity
@WithMockUser("user-alice")
@DisplayName("PortfolioRestController – WebMvc slice tests")
class PortfolioRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PortfolioLifecycleUseCase portfolioLifecycleUseCase;
    @MockitoBean
    private CashManagementUseCase cashManagementUseCase;
    @MockitoBean
    private PortfolioStockOperationsUseCase portfolioStockOperationsUseCase;
    @MockitoBean
    private TransactionUseCase transactionUseCase;
    @MockitoBean
    private ReportingUseCase reportingUseCase;
    @MockitoBean
    private ValueHistoryUseCase valueHistoryUseCase;

    private static final String PORTFOLIO_ID = "p-1";
    private static final UserId ALICE = UserId.of("user-alice");
    private static final String NAME = "Savings";
    private static final LocalDateTime NOW = LocalDateTime.of(2025, 6, 15, 10, 0);

    private Portfolio samplePortfolio() {
        return new Portfolio(PortfolioId.of(PORTFOLIO_ID), ALICE, NAME, Money.of(1000), NOW);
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
            Portfolio portfolio = new Portfolio(PortfolioId.of(PORTFOLIO_ID), ALICE, NAME, Money.ZERO, NOW);
            when(portfolioLifecycleUseCase.createPortfolio(ALICE, NAME)).thenReturn(portfolio);

            mockMvc.perform(post("/api/portfolios")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"name\":\"Savings\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", containsString("/api/portfolios/p-1")))
                    .andExpect(jsonPath("$.id").value(PORTFOLIO_ID))
                    .andExpect(jsonPath("$.name").value(NAME))
                    .andExpect(jsonPath("$.cashBalance").value(0.00))
                    .andExpect(jsonPath("$.currency").value("USD"));

            verify(portfolioLifecycleUseCase).createPortfolio(ALICE, NAME);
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
            when(portfolioLifecycleUseCase.getPortfolio(ALICE, PortfolioId.of(PORTFOLIO_ID)))
                    .thenReturn(samplePortfolio());

            mockMvc.perform(get("/api/portfolios/{id}", PORTFOLIO_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(PORTFOLIO_ID))
                    .andExpect(jsonPath("$.name").value(NAME))
                    .andExpect(jsonPath("$.balance").value(1000.00));
        }

        @Test
        @SpecificationRef(value = "US-02.AC-2", level = TestLevel.INTEGRATION,
                feature = "get-portfolio.feature")
        @DisplayName("returns 404 when portfolio not found")
        void returns404WhenNotFound() throws Exception {
            when(portfolioLifecycleUseCase.getPortfolio(any(), any()))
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
            when(portfolioLifecycleUseCase.getPortfolios(ALICE))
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
            when(portfolioLifecycleUseCase.getPortfolios(ALICE)).thenReturn(List.of());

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

            verify(cashManagementUseCase).deposit(
                    ALICE, PortfolioId.of(PORTFOLIO_ID),
                    Money.of(new BigDecimal("500.00")));
        }

        @Test
        @SpecificationRef(value = "US-04.AC-4", level = TestLevel.INTEGRATION,
                feature = "deposit-funds.feature")
        @DisplayName("returns 404 when portfolio not found")
        void returns404WhenNotFound() throws Exception {
            doThrow(new PortfolioNotFoundException(PORTFOLIO_ID))
                    .when(cashManagementUseCase).deposit(any(), any(), any());

            mockMvc.perform(post("/api/portfolios/{id}/deposits", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":500.00}"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.title").value("Portfolio Not Found"));
        }

        @Test
        @DisplayName("ignores extra content after the JSON body, as with Jackson 2")
        void ignoresContentAfterTheBody() throws Exception {
            // Jackson 3 rejects this by default; application.properties keeps the old behavior.
            mockMvc.perform(post("/api/portfolios/{id}/deposits", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"amount\":500.00} {\"amount\":1}"))
                    .andExpect(status().isOk());

            verify(cashManagementUseCase).deposit(
                    ALICE, PortfolioId.of(PORTFOLIO_ID),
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

            verify(cashManagementUseCase).withdraw(
                    ALICE, PortfolioId.of(PORTFOLIO_ID),
                    Money.of(new BigDecimal("200.00")));
        }

        @Test
        @SpecificationRef(value = "US-05.AC-4", level = TestLevel.INTEGRATION,
                feature = "withdraw-funds.feature")
        @DisplayName("returns 409 when insufficient funds")
        void returns409WhenInsufficientFunds() throws Exception {
            doThrow(new InsufficientFundsException("Not enough cash"))
                    .when(cashManagementUseCase).withdraw(any(), any(), any());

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

            verify(portfolioStockOperationsUseCase).buyStock(
                    ALICE, PortfolioId.of(PORTFOLIO_ID),
                    Ticker.of("AAPL"),
                    ShareQuantity.positive(10));
        }

        @Test
        @SpecificationRef(value = "US-06.AC-3", level = TestLevel.INTEGRATION,
                feature = "buy-stocks.feature")
        @DisplayName("returns 409 when insufficient funds for purchase")
        void returns409WhenInsufficientFunds() throws Exception {
            doThrow(new InsufficientFundsException("Not enough cash for purchase"))
                    .when(portfolioStockOperationsUseCase).buyStock(any(), any(), any(), any());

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

            verifyNoInteractions(portfolioStockOperationsUseCase);
        }

        @Test
        @DisplayName("returns 400 when the quantity has decimals, and does not cut them")
        void returns400WhenQuantityHasDecimals() throws Exception {
            mockMvc.perform(post("/api/portfolios/{id}/purchases", PORTFOLIO_ID)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ticker\":\"AAPL\",\"quantity\":1.9}"))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(portfolioStockOperationsUseCase);
        }
    }

    // ── Sell Stock ───────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/portfolios/{id}/sales")
    class SellStock {

        @Test
        @SpecificationRef(value = "US-07.AC-1", level = TestLevel.INTEGRATION)
        @DisplayName("returns 200 OK with sale response on successful sale")
        void returns200WithSaleResponse() throws Exception {
            SellResult sellResult = SellResult.of(Money.of(1500), Money.of(1000));
            when(portfolioStockOperationsUseCase.sellStock(any(), any(), any(), any()))
                    .thenReturn(sellResult);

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
                    .when(portfolioStockOperationsUseCase).sellStock(any(), any(), any(), any());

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
                    .when(portfolioStockOperationsUseCase).sellStock(any(), any(), any(), any());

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
            DepositTransaction tx = new DepositTransaction(
                    TransactionId.of("tx-1"),
                    PortfolioId.of(PORTFOLIO_ID),
                    Money.of(500),
                    NOW);
            when(transactionUseCase.getTransactions(eq(ALICE), eq(PORTFOLIO_ID), any()))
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
        @SpecificationRef(value = "US-08.AC-1", level = TestLevel.INTEGRATION,
                feature = "get-transaction-history.feature")
        @DisplayName("a sale carries every field that the specification lists")
        void aSaleCarriesEveryField() throws Exception {
            SaleTransaction tx = new SaleTransaction(TransactionId.of("tx-2"), PortfolioId.of(PORTFOLIO_ID),
                    Ticker.of("AAPL"), ShareQuantity.of(5), Price.of("150.00"),
                    Money.of("750.00"), Money.of("250.00"), NOW);
            when(transactionUseCase.getTransactions(eq(ALICE), eq(PORTFOLIO_ID), any()))
                    .thenReturn(List.of(tx));

            mockMvc.perform(get("/api/portfolios/{id}/transactions", PORTFOLIO_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].id").value("tx-2"))
                    .andExpect(jsonPath("$[0].portfolioId").value(PORTFOLIO_ID))
                    .andExpect(jsonPath("$[0].type").value("SALE"))
                    .andExpect(jsonPath("$[0].ticker").value("AAPL"))
                    .andExpect(jsonPath("$[0].quantity").value(5))
                    .andExpect(jsonPath("$[0].unitPrice").value(150.00))
                    .andExpect(jsonPath("$[0].totalAmount").value(750.00))
                    .andExpect(jsonPath("$[0].profit").value(250.00))
                    .andExpect(jsonPath("$[0].createdAt").exists());
        }

        @Test
        @DisplayName("passes type filter parameter to use case")
        void passesTypeFilter() throws Exception {
            when(transactionUseCase.getTransactions(ALICE, PORTFOLIO_ID, Optional.of("DEPOSIT")))
                    .thenReturn(List.of());

            mockMvc.perform(get("/api/portfolios/{id}/transactions", PORTFOLIO_ID)
                            .param("type", "DEPOSIT"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));

            verify(transactionUseCase).getTransactions(ALICE, PORTFOLIO_ID, Optional.of("DEPOSIT"));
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
            HoldingPerformance hp = new HoldingPerformance(
                    "AAPL",
                    new BigDecimal("10"),
                    new BigDecimal("10"),
                    new BigDecimal("150.00"),
                    new BigDecimal("175.00"),
                    new BigDecimal("250.00"),
                    new BigDecimal("0.00"));
            when(reportingUseCase.getHoldingsPerformance(ALICE, PORTFOLIO_ID))
                    .thenReturn(List.of(hp));

            mockMvc.perform(get("/api/portfolios/{id}/holdings", PORTFOLIO_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].ticker").value("AAPL"))
                    .andExpect(jsonPath("$[0].currentPrice").value(175.00))
                    .andExpect(jsonPath("$[0].unrealizedGain").value(250.00));
        }
    }

    // ── Without a token ──────────────────────────────────────────────

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({
            "POST, /api/portfolios",
            "GET,  /api/portfolios",
            "GET,  /api/portfolios/p-1",
            "POST, /api/portfolios/p-1/deposits",
            "POST, /api/portfolios/p-1/withdrawals",
            "POST, /api/portfolios/p-1/purchases",
            "POST, /api/portfolios/p-1/sales",
            "GET,  /api/portfolios/p-1/transactions",
            "GET,  /api/portfolios/p-1/holdings",
            "GET,  /api/portfolios/p-1/value-history"
    })
    @WithAnonymousUser
    @DisplayName("returns 401 and calls no use case when nobody is signed in")
    @SpecificationRef(value = "US-13.AC-9", level = TestLevel.INTEGRATION, feature = "register-and-sign-in.feature")
    void returns401WithoutToken(String method, String path) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", containsString("Bearer")))
                .andExpect(jsonPath("$.title").value("Sign In Required"))
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(portfolioLifecycleUseCase, cashManagementUseCase,
                portfolioStockOperationsUseCase, transactionUseCase, reportingUseCase, valueHistoryUseCase);
    }

    // ── Value history ────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/portfolios/{id}/value-history")
    class GetValueHistory {

        @Test
        @DisplayName("returns the value and the net deposits of each day")
        @SpecificationRef(value = "US-11.AC-1", level = TestLevel.INTEGRATION, feature = "get-value-history.feature")
        void returnsEachDay() throws Exception {
            when(valueHistoryUseCase.getValueHistory(ALICE, PortfolioId.of(PORTFOLIO_ID))).thenReturn(List.of(
                    new ClosingValue(LocalDate.of(2026, 1, 2), Money.of("1000.00"), Money.of("1000.00")),
                    new ClosingValue(LocalDate.of(2026, 1, 3), Money.of("1012.50"), Money.of("1000.00"))));

            mockMvc.perform(get("/api/portfolios/{id}/value-history", PORTFOLIO_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[1].date").value("2026-01-03"))
                    .andExpect(jsonPath("$[1].value").value(1012.50))
                    .andExpect(jsonPath("$[1].netDeposits").value(1000.00));
        }

        @Test
        @DisplayName("returns 404 when the user has no such portfolio")
        @SpecificationRef(value = "US-11.AC-5", level = TestLevel.INTEGRATION, feature = "get-value-history.feature")
        void returns404() throws Exception {
            when(valueHistoryUseCase.getValueHistory(any(), any()))
                    .thenThrow(new PortfolioNotFoundException(PORTFOLIO_ID));

            mockMvc.perform(get("/api/portfolios/{id}/value-history", PORTFOLIO_ID))
                    .andExpect(status().isNotFound());
        }
    }

    @Test
    void exhaustedWriteConflictReturns409() throws Exception {
        doThrow(new OptimisticLockingFailureException("conflict"))
                .when(cashManagementUseCase).deposit(any(), any(), any());
        mockMvc.perform(post("/api/portfolios/{id}/deposits", PORTFOLIO_ID)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":10}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Concurrent Update"))
                // Spring uses this handler for every feature, so the text names no portfolio.
                .andExpect(jsonPath("$.detail").value("Another request changed the same data. Load it again and try again."));
    }
}
