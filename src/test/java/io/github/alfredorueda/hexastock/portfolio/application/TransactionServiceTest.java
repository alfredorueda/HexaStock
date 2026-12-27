package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.domain.Transaction;
import io.github.alfredorueda.hexastock.portfolio.persistence.TransactionRepository;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link TransactionService}.
 *
 * <p>The repository is a Mockito mock. The tests check that the service asks for the
 * right portfolio and turns each {@link Transaction} into the flat JSON record of the
 * API.</p>
 */
@Tag("fast")
@DisplayName("TransactionService")
class TransactionServiceTest {

    private TransactionRepository transactions;
    private TransactionService service;

    private static final String PORTFOLIO_ID = "portfolio-1";
    private static final Ticker AAPL = Ticker.of("AAPL");

    @BeforeEach
    void setUp() {
        transactions = mock(TransactionRepository.class);
        service = new TransactionService(transactions);
    }

    @Test
    @DisplayName("should return all transactions for a portfolio")
    @SpecificationRef(value = "US-08.AC-1", level = TestLevel.DOMAIN,
            feature = "get-transaction-history.feature")
    void returnsAllTransactions() {
        var deposit = Transaction.createDeposit(PORTFOLIO_ID, Money.of("1000.00"));
        var purchase = Transaction.createPurchase(PORTFOLIO_ID, AAPL,
                ShareQuantity.of(10), Price.of("100.00"));

        when(transactions.findByPortfolioId(PORTFOLIO_ID))
                .thenReturn(List.of(deposit, purchase));

        List<TransactionResponse> result = service.getTransactions(PORTFOLIO_ID, Optional.empty());

        assertEquals(2, result.size());
        verify(transactions).findByPortfolioId(PORTFOLIO_ID);
    }

    @Test
    @DisplayName("should return empty list when no transactions exist")
    void returnsEmptyList() {
        when(transactions.findByPortfolioId(PORTFOLIO_ID))
                .thenReturn(List.of());

        List<TransactionResponse> result = service.getTransactions(PORTFOLIO_ID, Optional.empty());

        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("should ask the repository for the requested portfolio id")
    void delegatesWithCorrectId() {
        when(transactions.findByPortfolioId(PORTFOLIO_ID))
                .thenReturn(List.of());

        service.getTransactions("portfolio-1", Optional.empty());

        verify(transactions).findByPortfolioId(PORTFOLIO_ID);
    }

    @Test
    @DisplayName("should map cash and stock transactions to the same flat shape")
    void mapsTransactionsToResponses() {
        var deposit = Transaction.createDeposit(PORTFOLIO_ID, Money.of("1000.00"));
        var purchase = Transaction.createPurchase(PORTFOLIO_ID, AAPL,
                ShareQuantity.of(10), Price.of("100.00"));
        when(transactions.findByPortfolioId(PORTFOLIO_ID)).thenReturn(List.of(deposit, purchase));

        List<TransactionResponse> result = service.getTransactions(PORTFOLIO_ID, Optional.empty());

        TransactionResponse cash = result.get(0);
        assertAll(
                () -> assertEquals(deposit.getId(), cash.id()),
                () -> assertEquals(PORTFOLIO_ID, cash.portfolioId()),
                () -> assertEquals("DEPOSIT", cash.type()),
                () -> assertNull(cash.ticker()),
                () -> assertEquals(0, cash.quantity()),
                () -> assertNull(cash.unitPrice()),
                () -> assertEquals(new BigDecimal("1000.00"), cash.totalAmount()),
                () -> assertEquals(new BigDecimal("0.00"), cash.profit())
        );

        TransactionResponse stock = result.get(1);
        assertAll(
                () -> assertEquals("PURCHASE", stock.type()),
                () -> assertEquals("AAPL", stock.ticker()),
                () -> assertEquals(10, stock.quantity()),
                () -> assertEquals(new BigDecimal("100.00"), stock.unitPrice()),
                () -> assertEquals(new BigDecimal("1000.00"), stock.totalAmount())
        );
    }

    @Test
    @DisplayName("should accept a type filter but not apply it yet")
    void acceptsButIgnoresTypeFilter() {
        var deposit = Transaction.createDeposit(PORTFOLIO_ID, Money.of("1000.00"));
        var purchase = Transaction.createPurchase(PORTFOLIO_ID, AAPL,
                ShareQuantity.of(10), Price.of("100.00"));
        when(transactions.findByPortfolioId(PORTFOLIO_ID)).thenReturn(List.of(deposit, purchase));

        List<TransactionResponse> result = service.getTransactions(PORTFOLIO_ID, Optional.of("DEPOSIT"));

        assertEquals(2, result.size());
    }
}
