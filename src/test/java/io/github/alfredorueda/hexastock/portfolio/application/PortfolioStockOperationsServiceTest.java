package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.marketdata.application.StockPriceService;
import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.portfolio.domain.InsufficientFundsException;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.TransactionType;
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
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link PortfolioStockOperationsService}.
 *
 * <p>The two repositories and the market-data {@link StockPriceService} are Mockito
 * mocks, so no database or price provider is involved. The tests check the steps of
 * the use case: lock the portfolio, get the price, let the portfolio buy or sell,
 * record the transaction.</p>
 */
@Tag("fast")
@DisplayName("PortfolioStockOperationsService")
class PortfolioStockOperationsServiceTest {

    private PortfolioRepository portfolios;
    private TransactionRepository transactions;
    private StockPriceService stockPriceService;
    private PortfolioStockOperationsService service;

    private static final Ticker AAPL = Ticker.of("AAPL");

    @BeforeEach
    void setUp() {
        portfolios = mock(PortfolioRepository.class);
        transactions = mock(TransactionRepository.class);
        stockPriceService = mock(StockPriceService.class);
        service = new PortfolioStockOperationsService(portfolios, transactions, stockPriceService);
    }

    // ── buyStock ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("buyStock")
    class BuyStock {

        @Test
        @DisplayName("should buy stock and record purchase transaction")
        @SpecificationRef(value = "US-06.AC-1", level = TestLevel.DOMAIN,
                feature = "buy-stocks.feature")
        void buysStockSuccessfully() {
            Portfolio portfolio = Portfolio.create("Alice");
            portfolio.deposit(Money.of("5000.00"));
            String id = portfolio.getId();

            StockPrice stockPrice = new StockPrice(AAPL, Price.of("100.00"), Instant.now());
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));
            when(stockPriceService.getPrice(AAPL)).thenReturn(stockPrice);

            service.buyStock(id, AAPL, ShareQuantity.of(10));

            // Entity state changed: balance reduced by 10 × $100.00
            assertEquals(Money.of("4000.00"), portfolio.getBalance());
            assertEquals(ShareQuantity.of(10), portfolio.getHolding(AAPL).getTotalShares());

            // Transaction recorded with the market price
            ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactions).save(txCaptor.capture());
            Transaction recorded = txCaptor.getValue();
            assertEquals(TransactionType.PURCHASE, recorded.getType());
            assertEquals(AAPL, recorded.getTicker());
            assertEquals(Price.of("100.00"), recorded.getUnitPrice());
            assertEquals(Money.of("1000.00"), recorded.getTotalAmount());

            // No explicit save: JPA writes the loaded portfolio at commit
            verify(portfolios, never()).save(any());
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException for unknown portfolio")
        @SpecificationRef(value = "US-06.AC-8", level = TestLevel.DOMAIN,
                feature = "buy-stocks.feature")
        void throwsWhenPortfolioNotFound() {
            String id = "non-existent";
            ShareQuantity qty = ShareQuantity.of(5);
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> service.buyStock(id, AAPL, qty));

            verifyNoInteractions(stockPriceService);
            verifyNoInteractions(transactions);
        }

        @Test
        @DisplayName("should record nothing when the portfolio cannot pay")
        @SpecificationRef(value = "US-06.AC-3", level = TestLevel.DOMAIN,
                feature = "buy-stocks.feature")
        void recordsNothingWhenFundsAreInsufficient() {
            Portfolio portfolio = Portfolio.create("Alice");
            portfolio.deposit(Money.of("50.00"));
            String id = portfolio.getId();
            ShareQuantity qty = ShareQuantity.of(10);
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));
            when(stockPriceService.getPrice(AAPL))
                    .thenReturn(new StockPrice(AAPL, Price.of("100.00"), Instant.now()));

            assertThrows(InsufficientFundsException.class, () -> service.buyStock(id, AAPL, qty));

            verifyNoInteractions(transactions);
        }

        @Test
        @DisplayName("should let a price provider failure through and record nothing")
        void propagatesPriceProviderFailure() {
            Portfolio portfolio = Portfolio.create("Alice");
            portfolio.deposit(Money.of("5000.00"));
            String id = portfolio.getId();
            ShareQuantity qty = ShareQuantity.of(10);
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));
            when(stockPriceService.getPrice(AAPL)).thenThrow(new ExternalApiException("Provider down"));

            assertThrows(ExternalApiException.class, () -> service.buyStock(id, AAPL, qty));

            assertEquals(Money.of("5000.00"), portfolio.getBalance());
            verifyNoInteractions(transactions);
        }

        @Test
        @DisplayName("should verify correct call sequence: portfolio → price → transaction")
        void callSequence() {
            Portfolio portfolio = Portfolio.create("Alice");
            portfolio.deposit(Money.of("5000.00"));
            String id = portfolio.getId();

            StockPrice stockPrice = new StockPrice(AAPL, Price.of("50.00"), Instant.now());
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));
            when(stockPriceService.getPrice(AAPL)).thenReturn(stockPrice);

            service.buyStock(id, AAPL, ShareQuantity.of(2));

            var inOrder = inOrder(portfolios, stockPriceService, transactions);
            inOrder.verify(portfolios).findByIdForUpdate(id);
            inOrder.verify(stockPriceService).getPrice(AAPL);
            inOrder.verify(transactions).save(any(Transaction.class));
        }
    }

    // ── sellStock ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("sellStock")
    class SellStock {

        @Test
        @DisplayName("should sell stock, record sale, and return the sale response")
        @SpecificationRef(value = "US-07.FIFO-1", level = TestLevel.DOMAIN,
                feature = "sell-stocks.feature")
        void sellsStockSuccessfully() {
            Portfolio portfolio = Portfolio.create("Bob");
            portfolio.deposit(Money.of("5000.00"));
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));
            String id = portfolio.getId();

            StockPrice sellPrice = new StockPrice(AAPL, Price.of("120.00"), Instant.now());
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));
            when(stockPriceService.getPrice(AAPL)).thenReturn(sellPrice);

            SaleResponse result = service.sellStock(id, AAPL, ShareQuantity.of(5));

            assertNotNull(result);
            assertEquals(id, result.portfolioId());
            assertEquals("AAPL", result.ticker());
            assertEquals(5, result.quantity());
            // 5 shares × $120 = $600 proceeds
            assertEquals(new BigDecimal("600.00"), result.proceeds());
            // 5 shares × $100 = $500 cost basis
            assertEquals(new BigDecimal("500.00"), result.costBasis());
            // $600 - $500 = $100 profit
            assertEquals(new BigDecimal("100.00"), result.profit());

            ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactions).save(txCaptor.capture());
            Transaction recorded = txCaptor.getValue();
            assertEquals(TransactionType.SALE, recorded.getType());
            assertEquals(Money.of("600.00"), recorded.getTotalAmount());
            assertEquals(Money.of("100.00"), recorded.getProfit());

            verify(portfolios, never()).save(any());
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException for unknown portfolio")
        void throwsWhenPortfolioNotFound() {
            String id = "non-existent";
            ShareQuantity qty = ShareQuantity.of(5);
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> service.sellStock(id, AAPL, qty));

            verifyNoInteractions(stockPriceService);
            verifyNoInteractions(transactions);
        }

        @Test
        @DisplayName("should verify correct call sequence: portfolio → price → transaction")
        void callSequence() {
            Portfolio portfolio = Portfolio.create("Bob");
            portfolio.deposit(Money.of("5000.00"));
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));
            String id = portfolio.getId();

            StockPrice sellPrice = new StockPrice(AAPL, Price.of("120.00"), Instant.now());
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));
            when(stockPriceService.getPrice(AAPL)).thenReturn(sellPrice);

            service.sellStock(id, AAPL, ShareQuantity.of(3));

            var inOrder = inOrder(portfolios, stockPriceService, transactions);
            inOrder.verify(portfolios).findByIdForUpdate(id);
            inOrder.verify(stockPriceService).getPrice(AAPL);
            inOrder.verify(transactions).save(any(Transaction.class));
        }
    }
}
