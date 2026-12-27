package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.marketdata.application.StockPriceService;
import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.portfolio.domain.HoldingPerformanceCalculator;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.Transaction;
import io.github.alfredorueda.hexastock.portfolio.persistence.PortfolioRepository;
import io.github.alfredorueda.hexastock.portfolio.persistence.TransactionRepository;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReportingService}.
 *
 * <p>This is an <strong>application-layer</strong> test: the two repositories and the
 * market-data {@link StockPriceService} are mocked so that no I/O takes place. The
 * service uses the real {@link HoldingPerformanceCalculator}, a plain domain class with
 * no side effects, so the tests also check that the numbers come out right.</p>
 */
@Tag("fast")
@DisplayName("ReportingService")
class ReportingServiceTest {

    private PortfolioRepository portfolios;
    private TransactionRepository transactions;
    private StockPriceService stockPriceService;

    private ReportingService reportingService;

    private static final Ticker AAPL = Ticker.of("AAPL");

    @BeforeEach
    void setUp() {
        portfolios = mock(PortfolioRepository.class);
        transactions = mock(TransactionRepository.class);
        stockPriceService = mock(StockPriceService.class);

        reportingService = new ReportingService(portfolios, transactions, stockPriceService);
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
            when(portfolios.findById(unknownId)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> reportingService.getHoldingsPerformance(unknownId));

            // Verify no further calls were made
            verifyNoInteractions(transactions);
            verifyNoInteractions(stockPriceService);
        }
    }

    @Nested
    @DisplayName("Portfolio exists")
    class PortfolioExists {

        @Test
        @DisplayName("empty portfolio with no holdings — returns empty list")
        @SpecificationRef(value = "US-09.AC-2", level = TestLevel.DOMAIN, feature = "get-holdings-performance.feature")
        void emptyPortfolio() {
            var portfolio = Portfolio.create("Owner");
            var id = portfolio.getId();

            when(portfolios.findById(id)).thenReturn(Optional.of(portfolio));
            when(transactions.findByPortfolioId(id)).thenReturn(List.of());
            when(stockPriceService.getPrices(Set.of())).thenReturn(Map.of());

            var result = reportingService.getHoldingsPerformance(id);

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("portfolio with one holding — delegates to calculator correctly")
        @SpecificationRef(value = "US-09.AC-1", level = TestLevel.DOMAIN, feature = "get-holdings-performance.feature")
        void singleHolding() {
            var portfolio = Portfolio.create("Owner");
            portfolio.deposit(Money.of("5000.00"));
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));
            var id = portfolio.getId();

            var purchase = Transaction.createPurchase(id, AAPL,
                    ShareQuantity.of(10), Price.of("100.00"));
            var livePrice = new StockPrice(AAPL, Price.of("120.00"), Instant.now());

            when(portfolios.findById(id)).thenReturn(Optional.of(portfolio));
            when(transactions.findByPortfolioId(id)).thenReturn(List.of(purchase));
            when(stockPriceService.getPrices(Set.of(AAPL)))
                    .thenReturn(Map.of(AAPL, livePrice));

            var result = reportingService.getHoldingsPerformance(id);

            assertEquals(1, result.size());
            var h = result.getFirst();

            assertAll(
                    () -> assertEquals("AAPL", h.ticker()),
                    () -> assertEquals(new BigDecimal("10"), h.quantity()),
                    () -> assertEquals(new BigDecimal("10"), h.remaining()),
                    () -> assertEquals(new BigDecimal("100.00"), h.averagePurchasePrice()),
                    () -> assertEquals(new BigDecimal("120.00"), h.currentPrice()),
                    () -> assertEquals(new BigDecimal("200.00"), h.unrealizedGain()) // (120-100)*10
            );
        }

        @Test
        @DisplayName("reads the portfolio without locking it")
        void readsWithoutLock() {
            var portfolio = Portfolio.create("Owner");
            var id = portfolio.getId();
            when(portfolios.findById(id)).thenReturn(Optional.of(portfolio));
            when(transactions.findByPortfolioId(id)).thenReturn(List.of());
            when(stockPriceService.getPrices(anySet())).thenReturn(Map.of());

            reportingService.getHoldingsPerformance(id);

            verify(portfolios, never()).findByIdForUpdate(any());
        }

        @Test
        @DisplayName("lets a price provider failure through")
        void propagatesPriceProviderFailure() {
            var portfolio = Portfolio.create("Owner");
            portfolio.deposit(Money.of("5000.00"));
            portfolio.buy(AAPL, ShareQuantity.of(5), Price.of("50.00"));
            var id = portfolio.getId();
            when(portfolios.findById(id)).thenReturn(Optional.of(portfolio));
            when(transactions.findByPortfolioId(id)).thenReturn(List.of());
            when(stockPriceService.getPrices(anySet())).thenThrow(new ExternalApiException("Provider down"));

            assertThrows(ExternalApiException.class, () -> reportingService.getHoldingsPerformance(id));
        }

        @Test
        @DisplayName("verifies correct call sequence")
        void callSequence() {
            var portfolio = Portfolio.create("Owner");
            portfolio.deposit(Money.of("5000.00"));
            portfolio.buy(AAPL, ShareQuantity.of(5), Price.of("50.00"));
            var id = portfolio.getId();

            when(portfolios.findById(id)).thenReturn(Optional.of(portfolio));
            when(transactions.findByPortfolioId(id)).thenReturn(List.of());
            when(stockPriceService.getPrices(anySet())).thenReturn(Map.of());

            reportingService.getHoldingsPerformance(id);

            // Verify ordering: portfolio first, then transactions, then prices
            var inOrder = inOrder(portfolios, transactions, stockPriceService);
            inOrder.verify(portfolios).findById(id);
            inOrder.verify(transactions).findByPortfolioId(id);
            inOrder.verify(stockPriceService).getPrices(anySet());
        }
    }
}
