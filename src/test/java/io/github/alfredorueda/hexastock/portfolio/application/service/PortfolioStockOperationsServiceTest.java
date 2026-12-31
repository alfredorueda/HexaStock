package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.SellResult;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.TransactionType;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link PortfolioStockOperationsService}.
 *
 * <p>The two outgoing ports ({@link PortfolioPort} and {@link TransactionPort}) and the
 * market-data use case ({@link GetStockPriceUseCase}) are mocked so no I/O takes place. Tests verify
 * correct orchestration: fetch portfolio, fetch price, execute domain operation,
 * persist, record transaction.</p>
 */
@Tag("fast")
@DisplayName("PortfolioStockOperationsService")
class PortfolioStockOperationsServiceTest {

    private static final UserId ALICE = UserId.of("user-alice");

    private PortfolioPort portfolioPort;
    private GetStockPriceUseCase getStockPriceUseCase;
    private TransactionPort transactionPort;
    private PortfolioStockOperationsService service;

    private static final Ticker AAPL = Ticker.of("AAPL");

    @BeforeEach
    void setUp() {
        portfolioPort = mock(PortfolioPort.class);
        getStockPriceUseCase = mock(GetStockPriceUseCase.class);
        transactionPort = mock(TransactionPort.class);
        service = new PortfolioStockOperationsService(
                portfolioPort, getStockPriceUseCase, transactionPort);
    }

    // ── buyStock ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("buyStock")
    class BuyStock {

        @Test
        @DisplayName("should buy stock, save portfolio, and record purchase transaction")
        @SpecificationRef(value = "US-06.AC-1", level = TestLevel.DOMAIN,
                feature = "buy-stocks.feature")
        void buysStockSuccessfully() {
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            portfolio.deposit(Money.of("5000.00"));
            PortfolioId id = portfolio.getId();

            StockPrice stockPrice = new StockPrice(AAPL, Price.of("100.00"), Instant.now());
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));
            when(getStockPriceUseCase.getPrice(AAPL)).thenReturn(stockPrice);

            service.buyStock(ALICE, id, AAPL, ShareQuantity.of(10));

            // Domain state mutated: balance reduced by 10 × $100.00
            assertEquals(Money.of("4000.00"), portfolio.getBalance());

            // Portfolio persisted
            verify(portfolioPort).savePortfolio(portfolio);

            // Transaction recorded
            ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionPort).save(txCaptor.capture());
            Transaction recorded = txCaptor.getValue();
            assertEquals(TransactionType.PURCHASE, recorded.type());
            assertEquals(id, recorded.portfolioId());
            assertEquals(AAPL, recorded.ticker());
            assertEquals(ShareQuantity.of(10), recorded.quantity());
            assertEquals(Price.of("100.00"), recorded.unitPrice());
            assertEquals(Money.of("1000.00"), recorded.totalAmount());
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException for unknown portfolio")
        @SpecificationRef(value = "US-06.AC-8", level = TestLevel.DOMAIN,
                feature = "buy-stocks.feature")
        void throwsWhenPortfolioNotFound() {
            PortfolioId id = PortfolioId.of("non-existent");
            ShareQuantity qty = ShareQuantity.of(5);
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> service.buyStock(ALICE, id, AAPL, qty));

            verifyNoInteractions(getStockPriceUseCase);
            verifyNoInteractions(transactionPort);
        }

        @Test
        @DisplayName("should verify correct port call sequence: portfolio → price → save → transaction")
        void portCallSequence() {
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            portfolio.deposit(Money.of("5000.00"));
            PortfolioId id = portfolio.getId();

            StockPrice stockPrice = new StockPrice(AAPL, Price.of("50.00"), Instant.now());
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));
            when(getStockPriceUseCase.getPrice(AAPL)).thenReturn(stockPrice);

            service.buyStock(ALICE, id, AAPL, ShareQuantity.of(2));

            var inOrder = inOrder(portfolioPort, getStockPriceUseCase, transactionPort);
            inOrder.verify(portfolioPort).getPortfolioById(id);
            inOrder.verify(getStockPriceUseCase).getPrice(AAPL);
            inOrder.verify(portfolioPort).savePortfolio(portfolio);
            inOrder.verify(transactionPort).save(any(Transaction.class));
        }
    }

    // ── sellStock ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("sellStock")
    class SellStock {

        @Test
        @DisplayName("should sell stock, save portfolio, record sale, and return SellResult")
        @SpecificationRef(value = "US-07.AC-1", level = TestLevel.DOMAIN)
        void sellsStockSuccessfully() {
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            portfolio.deposit(Money.of("5000.00"));
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));
            PortfolioId id = portfolio.getId();

            StockPrice sellPrice = new StockPrice(AAPL, Price.of("120.00"), Instant.now());
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));
            when(getStockPriceUseCase.getPrice(AAPL)).thenReturn(sellPrice);

            SellResult result = service.sellStock(ALICE, id, AAPL, ShareQuantity.of(5));

            assertNotNull(result);
            // 5 shares × $120 = $600 proceeds
            assertEquals(Money.of("600.00"), result.proceeds());
            // 5 shares × $100 = $500 cost basis
            assertEquals(Money.of("500.00"), result.costBasis());
            // $600 - $500 = $100 profit
            assertEquals(Money.of("100.00"), result.profit());

            verify(portfolioPort).savePortfolio(portfolio);

            // The recorded sale carries the same amounts as the result
            ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionPort).save(txCaptor.capture());
            Transaction recorded = txCaptor.getValue();
            assertEquals(TransactionType.SALE, recorded.type());
            assertEquals(id, recorded.portfolioId());
            assertEquals(AAPL, recorded.ticker());
            assertEquals(ShareQuantity.of(5), recorded.quantity());
            assertEquals(Price.of("120.00"), recorded.unitPrice());
            assertEquals(result.proceeds(), recorded.totalAmount());
            assertEquals(result.profit(), recorded.profit());
        }

        @Test
        @DisplayName("a sale whose total cost exceeds the Money limit writes nothing")
        void costBasisOverflowSkipsBothWrites() {
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            // Each purchase fits in Money. The cost of the two lots together does not.
            Price price = Price.of("6" + "0".repeat(31));
            for (int i = 0; i < 2; i++) {
                portfolio.deposit(price.toMoney());
                portfolio.buy(AAPL, ShareQuantity.of(1), price);
            }
            PortfolioId id = portfolio.getId();
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));
            when(getStockPriceUseCase.getPrice(AAPL))
                    .thenReturn(new StockPrice(AAPL, Price.of("1.00"), Instant.now()));

            assertThrows(InvalidAmountException.class,
                    () -> service.sellStock(ALICE, id, AAPL, ShareQuantity.of(2)));

            verify(portfolioPort, never()).savePortfolio(any());
            verifyNoInteractions(transactionPort);
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException for unknown portfolio")
        void throwsWhenPortfolioNotFound() {
            PortfolioId id = PortfolioId.of("non-existent");
            ShareQuantity qty = ShareQuantity.of(5);
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> service.sellStock(ALICE, id, AAPL, qty));

            verifyNoInteractions(getStockPriceUseCase);
            verifyNoInteractions(transactionPort);
        }

        @Test
        @DisplayName("should verify correct port call sequence: portfolio → price → save → transaction")
        void portCallSequence() {
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            portfolio.deposit(Money.of("5000.00"));
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));
            PortfolioId id = portfolio.getId();

            StockPrice sellPrice = new StockPrice(AAPL, Price.of("120.00"), Instant.now());
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));
            when(getStockPriceUseCase.getPrice(AAPL)).thenReturn(sellPrice);

            service.sellStock(ALICE, id, AAPL, ShareQuantity.of(3));

            var inOrder = inOrder(portfolioPort, getStockPriceUseCase, transactionPort);
            inOrder.verify(portfolioPort).getPortfolioById(id);
            inOrder.verify(getStockPriceUseCase).getPrice(AAPL);
            inOrder.verify(portfolioPort).savePortfolio(portfolio);
            inOrder.verify(transactionPort).save(any(Transaction.class));
        }
    }
}
