package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link TransactionService}.
 *
 * <p>The outgoing ports ({@link PortfolioPort} and {@link TransactionPort}) are mocked.
 * Tests verify delegation and that an unknown portfolio is rejected.</p>
 */
@Tag("fast")
@DisplayName("TransactionService")
class TransactionServiceTest {

    private static final UserId ALICE = UserId.of("user-alice");

    private PortfolioPort portfolioPort;
    private TransactionPort transactionPort;
    private TransactionService service;

    private static final PortfolioId PORTFOLIO_ID = PortfolioId.of("portfolio-1");
    private static final Ticker AAPL = Ticker.of("AAPL");

    @BeforeEach
    void setUp() {
        transactionPort = mock(TransactionPort.class);
        portfolioPort = mock(PortfolioPort.class);
        when(portfolioPort.getPortfolioById(PORTFOLIO_ID)).thenReturn(Optional.of(
                new Portfolio(PORTFOLIO_ID, ALICE, "Savings", Money.ZERO, LocalDateTime.now())));
        service = new TransactionService(portfolioPort, transactionPort);
    }

    @Test
    @DisplayName("should return all transactions for a portfolio")
    @SpecificationRef(value = "US-08.AC-1", level = TestLevel.DOMAIN,
            feature = "get-transaction-history.feature")
    void returnsAllTransactions() {
        var deposit = Transaction.createDeposit(PORTFOLIO_ID, Money.of("1000.00"));
        var purchase = Transaction.createPurchase(PORTFOLIO_ID, AAPL,
                ShareQuantity.of(10), Price.of("100.00"));

        when(transactionPort.getTransactionsByPortfolioId(PORTFOLIO_ID))
                .thenReturn(List.of(deposit, purchase));

        List<Transaction> result = service.getTransactions(ALICE, PORTFOLIO_ID.value(), Optional.empty());

        assertEquals(2, result.size());
        verify(transactionPort).getTransactionsByPortfolioId(PORTFOLIO_ID);
    }

    @Test
    @DisplayName("should return empty list when no transactions exist")
    void returnsEmptyList() {
        when(transactionPort.getTransactionsByPortfolioId(PORTFOLIO_ID))
                .thenReturn(List.of());

        List<Transaction> result = service.getTransactions(ALICE, PORTFOLIO_ID.value(), Optional.empty());

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("should delegate with correct PortfolioId conversion")
    void delegatesWithCorrectId() {
        when(transactionPort.getTransactionsByPortfolioId(PORTFOLIO_ID))
                .thenReturn(List.of());

        service.getTransactions(ALICE, "portfolio-1", Optional.empty());

        verify(transactionPort).getTransactionsByPortfolioId(PORTFOLIO_ID);
    }

    @Test
    @DisplayName("should throw PortfolioNotFoundException for unknown portfolio")
    void throwsWhenPortfolioNotFound() {
        when(portfolioPort.getPortfolioById(PORTFOLIO_ID)).thenReturn(Optional.empty());

        assertThrows(PortfolioNotFoundException.class,
                () -> service.getTransactions(ALICE, PORTFOLIO_ID.value(), Optional.empty()));
        verifyNoInteractions(transactionPort);
    }
}
