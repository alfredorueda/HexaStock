package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.domain.InsufficientFundsException;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.TransactionType;
import io.github.alfredorueda.hexastock.portfolio.persistence.PortfolioRepository;
import io.github.alfredorueda.hexastock.portfolio.persistence.TransactionRepository;
import io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link CashManagementService}.
 *
 * <p>The two repositories are Mockito mocks, so no database is involved. The tests
 * check how the service coordinates the use case: lock the portfolio, let the entity
 * apply the rule, record the transaction.</p>
 *
 * <p>The service never calls {@code portfolios.save(...)}: inside the real transaction
 * JPA writes the changed balance at commit (dirty checking). The tests check that too.</p>
 */
@Tag("fast")
@DisplayName("CashManagementService")
class CashManagementServiceTest {

    private PortfolioRepository portfolios;
    private TransactionRepository transactions;
    private CashManagementService service;

    @BeforeEach
    void setUp() {
        portfolios = mock(PortfolioRepository.class);
        transactions = mock(TransactionRepository.class);
        service = new CashManagementService(portfolios, transactions);
    }

    // ── deposit ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("deposit")
    class Deposit {

        @Test
        @DisplayName("should deposit funds and record transaction")
        @SpecificationRef(value = "US-04.AC-1", level = TestLevel.DOMAIN,
                feature = "deposit-funds.feature")
        void depositsAndRecordsTransaction() {
            Portfolio portfolio = Portfolio.create("Alice");
            String id = portfolio.getId();
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));

            Money amount = Money.of("500.00");
            service.deposit(id, amount);

            // Balance updated in the entity
            assertEquals(new BigDecimal("500.00"), portfolio.getBalance().amount());

            // Transaction recorded
            ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactions).save(txCaptor.capture());
            Transaction recorded = txCaptor.getValue();
            assertEquals(TransactionType.DEPOSIT, recorded.getType());
            assertEquals(id, recorded.getPortfolioId());
            assertEquals(amount, recorded.getTotalAmount());

            // No explicit save: JPA writes the loaded portfolio at commit
            verify(portfolios, never()).save(any());
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException for unknown portfolio")
        @SpecificationRef(value = "US-04.AC-4", level = TestLevel.DOMAIN,
                feature = "deposit-funds.feature")
        void throwsWhenPortfolioNotFound() {
            String id = "non-existent";
            Money amount = Money.of("100.00");
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.empty());

            PortfolioNotFoundException exception = assertThrows(PortfolioNotFoundException.class,
                    () -> service.deposit(id, amount));

            assertEquals("Portfolio not found with id: non-existent", exception.getMessage());
            verifyNoInteractions(transactions);
        }

        @Test
        @DisplayName("should record nothing when the portfolio rejects the amount")
        @SpecificationRef(value = "US-04.AC-2", level = TestLevel.DOMAIN,
                feature = "deposit-funds.feature")
        void recordsNothingWhenAmountIsRejected() {
            Portfolio portfolio = Portfolio.create("Alice");
            String id = portfolio.getId();
            Money zero = Money.ZERO;
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));

            assertThrows(InvalidAmountException.class, () -> service.deposit(id, zero));

            verifyNoInteractions(transactions);
        }

        @Test
        @DisplayName("should verify correct repository call sequence")
        void repositoryCallSequence() {
            Portfolio portfolio = Portfolio.create("Alice");
            String id = portfolio.getId();
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));

            service.deposit(id, Money.of("100.00"));

            var inOrder = inOrder(portfolios, transactions);
            inOrder.verify(portfolios).findByIdForUpdate(id);
            inOrder.verify(transactions).save(any(Transaction.class));
            verifyNoMoreInteractions(portfolios);
        }
    }

    // ── withdraw ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("withdraw")
    class Withdraw {

        @Test
        @DisplayName("should withdraw funds and record transaction")
        @SpecificationRef(value = "US-05.AC-1", level = TestLevel.DOMAIN,
                feature = "withdraw-funds.feature")
        void withdrawsAndRecordsTransaction() {
            Portfolio portfolio = Portfolio.create("Bob");
            portfolio.deposit(Money.of("1000.00"));
            String id = portfolio.getId();
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));

            Money amount = Money.of("300.00");
            service.withdraw(id, amount);

            // Balance reduced
            assertEquals(new BigDecimal("700.00"), portfolio.getBalance().amount());

            // Transaction recorded
            ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactions).save(txCaptor.capture());
            assertEquals(TransactionType.WITHDRAWAL, txCaptor.getValue().getType());
            assertEquals(amount, txCaptor.getValue().getTotalAmount());
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException for unknown portfolio")
        @SpecificationRef(value = "US-05.AC-6", level = TestLevel.DOMAIN,
                feature = "withdraw-funds.feature")
        void throwsWhenPortfolioNotFound() {
            String id = "non-existent";
            Money amount = Money.of("100.00");
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> service.withdraw(id, amount));

            verifyNoInteractions(transactions);
        }

        @Test
        @DisplayName("should record nothing when the balance is too small")
        @SpecificationRef(value = "US-05.AC-4", level = TestLevel.DOMAIN,
                feature = "withdraw-funds.feature")
        void recordsNothingWhenFundsAreInsufficient() {
            Portfolio portfolio = Portfolio.create("Bob");
            portfolio.deposit(Money.of("100.00"));
            String id = portfolio.getId();
            Money tooMuch = Money.of("500.00");
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));

            assertThrows(InsufficientFundsException.class, () -> service.withdraw(id, tooMuch));

            assertEquals(Money.of("100.00"), portfolio.getBalance());
            verifyNoInteractions(transactions);
        }

        @Test
        @DisplayName("should verify correct repository call sequence")
        void repositoryCallSequence() {
            Portfolio portfolio = Portfolio.create("Bob");
            portfolio.deposit(Money.of("500.00"));
            String id = portfolio.getId();
            when(portfolios.findByIdForUpdate(id)).thenReturn(Optional.of(portfolio));

            service.withdraw(id, Money.of("200.00"));

            var inOrder = inOrder(portfolios, transactions);
            inOrder.verify(portfolios).findByIdForUpdate(id);
            inOrder.verify(transactions).save(any(Transaction.class));
            verifyNoMoreInteractions(portfolios);
        }
    }
}
