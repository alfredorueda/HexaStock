package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.TransactionType;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link CashManagementService}.
 *
 * <p>The two outgoing ports ({@link PortfolioPort} and {@link TransactionPort})
 * are mocked so no I/O takes place. Tests verify the orchestration sequence:
 * fetch portfolio, mutate domain object, save, record transaction.</p>
 */
@Tag("fast")
@DisplayName("CashManagementService")
class CashManagementServiceTest {

    private static final UserId ALICE = UserId.of("user-alice");

    private PortfolioPort portfolioPort;
    private TransactionPort transactionPort;
    private CashManagementService service;

    @BeforeEach
    void setUp() {
        portfolioPort = mock(PortfolioPort.class);
        transactionPort = mock(TransactionPort.class);
        service = new CashManagementService(portfolioPort, transactionPort);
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
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            PortfolioId id = portfolio.getId();
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));

            Money amount = Money.of("500.00");
            service.deposit(ALICE, id, amount);

            // Balance updated in domain
            assertEquals(new BigDecimal("500.00"), portfolio.getBalance().amount());

            // Portfolio saved
            verify(portfolioPort).savePortfolio(portfolio);

            // Transaction recorded
            ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionPort).save(txCaptor.capture());
            Transaction recorded = txCaptor.getValue();
            assertEquals(TransactionType.DEPOSIT, recorded.type());
            assertEquals(id, recorded.portfolioId());
            assertEquals(amount, recorded.totalAmount());
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException for unknown portfolio")
        @SpecificationRef(value = "US-04.AC-4", level = TestLevel.DOMAIN,
                feature = "deposit-funds.feature")
        void throwsWhenPortfolioNotFound() {
            PortfolioId id = PortfolioId.of("non-existent");
            Money amount = Money.of("100.00");
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> service.deposit(ALICE, id, amount));

            verifyNoInteractions(transactionPort);
        }

        @Test
        @DisplayName("should verify correct port call sequence")
        void portCallSequence() {
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            PortfolioId id = portfolio.getId();
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));

            service.deposit(ALICE, id, Money.of("100.00"));

            var inOrder = inOrder(portfolioPort, transactionPort);
            inOrder.verify(portfolioPort).getPortfolioById(id);
            inOrder.verify(portfolioPort).savePortfolio(portfolio);
            inOrder.verify(transactionPort).save(any(Transaction.class));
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
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            portfolio.deposit(Money.of("1000.00"));
            PortfolioId id = portfolio.getId();
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));

            Money amount = Money.of("300.00");
            service.withdraw(ALICE, id, amount);

            // Balance reduced
            assertEquals(new BigDecimal("700.00"), portfolio.getBalance().amount());

            // Portfolio saved
            verify(portfolioPort).savePortfolio(portfolio);

            // Transaction recorded
            ArgumentCaptor<Transaction> txCaptor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionPort).save(txCaptor.capture());
            Transaction recorded = txCaptor.getValue();
            assertEquals(TransactionType.WITHDRAWAL, recorded.type());
            assertEquals(id, recorded.portfolioId());
            assertEquals(amount, recorded.totalAmount());
        }

        @Test
        @DisplayName("should throw PortfolioNotFoundException for unknown portfolio")
        @SpecificationRef(value = "US-05.AC-6", level = TestLevel.DOMAIN,
                feature = "withdraw-funds.feature")
        void throwsWhenPortfolioNotFound() {
            PortfolioId id = PortfolioId.of("non-existent");
            Money amount = Money.of("100.00");
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.empty());

            assertThrows(PortfolioNotFoundException.class,
                    () -> service.withdraw(ALICE, id, amount));

            verifyNoInteractions(transactionPort);
        }

        @Test
        @DisplayName("should verify correct port call sequence")
        void portCallSequence() {
            Portfolio portfolio = Portfolio.create(ALICE, "Savings");
            portfolio.deposit(Money.of("500.00"));
            PortfolioId id = portfolio.getId();
            when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));

            service.withdraw(ALICE, id, Money.of("200.00"));

            var inOrder = inOrder(portfolioPort, transactionPort);
            inOrder.verify(portfolioPort).getPortfolioById(id);
            inOrder.verify(portfolioPort).savePortfolio(portfolio);
            inOrder.verify(transactionPort).save(any(Transaction.class));
        }
    }
}
