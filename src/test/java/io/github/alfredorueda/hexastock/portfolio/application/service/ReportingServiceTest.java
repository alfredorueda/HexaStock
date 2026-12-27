package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.HoldingPerformanceCalculator;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReportingService}.
 *
 * <p>This is an <strong>application-layer</strong> test: the two outgoing ports
 * ({@link PortfolioPort} and {@link TransactionPort}) and the market-data use case
 * ({@link GetStockPriceUseCase}) are mocked so that no I/O takes place.  The real
 * {@link HoldingPerformanceCalculator} is used because it is a pure domain
 * service with no side effects — using the real implementation gives higher
 * confidence than mocking it.</p>
 */
@Tag("fast")
@DisplayName("ReportingService")
class ReportingServiceTest {

    private static final UserId ALICE = UserId.of("user-alice");

    // ── Mocks: two outgoing ports and the market-data use case ──────────
    private PortfolioPort portfolioPort;
    private TransactionPort transactionPort;
    private GetStockPriceUseCase getStockPriceUseCase;

    // ── Real domain service (no I/O, safe to use directly) ──────────────
    private HoldingPerformanceCalculator calculator;

    // ── System under test ───────────────────────────────────────────────
    private ReportingService reportingService;

    private static final Ticker AAPL = Ticker.of("AAPL");

    @BeforeEach
    void setUp() {
        portfolioPort = mock(PortfolioPort.class);
        transactionPort = mock(TransactionPort.class);
        getStockPriceUseCase = mock(GetStockPriceUseCase.class);
        calculator = new HoldingPerformanceCalculator();

        reportingService = new ReportingService(
                transactionPort, getStockPriceUseCase,
                portfolioPort, calculator);
    }

    // ────────────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Portfolio not found")
    class PortfolioNotFound {

        @Test
        @DisplayName("should throw PortfolioNotFoundException for unknown ID")
        @SpecificationRef(value = "US-09.AC-3", level = TestLevel.DOMAIN, feature = "get-holdings-performance.feature")
        void unknownId() {
            var unknownId = "non-existent-id";
            when(portfolioPort.getPortfolioById(PortfolioId.of(unknownId)))
                    .thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> reportingService.getHoldingsPerformance(ALICE, unknownId));

            // Verify no further port calls were made
            verifyNoInteractions(transactionPort);
            verifyNoInteractions(getStockPriceUseCase);
        }
    }

    @Nested
    @DisplayName("Portfolio exists")
    class PortfolioExists {

        @Test
        @DisplayName("empty portfolio with no holdings — returns empty list")
        @SpecificationRef(value = "US-09.AC-2", level = TestLevel.DOMAIN, feature = "get-holdings-performance.feature")
        void emptyPortfolio() {
            var portfolio = Portfolio.create(ALICE, "Savings");
            var id = portfolio.getId();

            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));
            when(transactionPort.getTransactionsByPortfolioId(id)).thenReturn(List.of());
            when(getStockPriceUseCase.getPrices(Set.of())).thenReturn(Map.of());

            var result = reportingService.getHoldingsPerformance(ALICE, id.value());

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("portfolio with one holding — delegates to calculator correctly")
        @SpecificationRef(value = "US-09.AC-1", level = TestLevel.DOMAIN, feature = "get-holdings-performance.feature")
        void singleHolding() {
            var portfolio = Portfolio.create(ALICE, "Savings");
            portfolio.deposit(Money.of("5000.00"));
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));
            var id = portfolio.getId();

            var purchase = Transaction.createPurchase(id, AAPL,
                    ShareQuantity.of(10), Price.of("100.00"));
            var livePrice = new StockPrice(AAPL, Price.of("120.00"), Instant.now());

            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));
            when(transactionPort.getTransactionsByPortfolioId(id)).thenReturn(List.of(purchase));
            when(getStockPriceUseCase.getPrices(Set.of(AAPL)))
                    .thenReturn(Map.of(AAPL, livePrice));

            var result = reportingService.getHoldingsPerformance(ALICE, id.value());

            assertEquals(1, result.size());
            var h = result.getFirst();

            assertAll(
                    () -> assertEquals("AAPL", h.ticker()),
                    () -> assertEquals(new BigDecimal("10"), h.quantity()),
                    () -> assertEquals(new BigDecimal("10"), h.remaining()),
                    () -> assertEquals(new BigDecimal("200.00"), h.unrealizedGain()) // (120-100)*10
            );
        }

        @Test
        @DisplayName("verifies correct port call sequence")
        void portCallSequence() {
            var portfolio = Portfolio.create(ALICE, "Savings");
            portfolio.deposit(Money.of("5000.00"));
            portfolio.buy(AAPL, ShareQuantity.of(5), Price.of("50.00"));
            var id = portfolio.getId();

            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));
            when(transactionPort.getTransactionsByPortfolioId(id)).thenReturn(List.of());
            when(getStockPriceUseCase.getPrices(anySet())).thenReturn(Map.of());

            reportingService.getHoldingsPerformance(ALICE, id.value());

            // Verify ordering: portfolio first, then transactions, then prices
            var inOrder = inOrder(portfolioPort, transactionPort, getStockPriceUseCase);
            inOrder.verify(portfolioPort).getPortfolioById(id);
            inOrder.verify(transactionPort).getTransactionsByPortfolioId(id);
            inOrder.verify(getStockPriceUseCase).getPrices(anySet());
        }
    }
}
