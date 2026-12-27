package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Domain unit tests for the {@link Transaction} entity.
 *
 * <p>One class stores the four kinds of transaction. Each factory method checks the
 * fields its kind needs and fills the others with the same defaults (no ticker, zero
 * quantity, zero profit), so the JSON of the history keeps one flat shape.</p>
 */
@Tag("fast")
@DisplayName("Transaction entity")
class TransactionTest {

    private static final String PID = "portfolio-1";
    private static final Ticker AAPL = Ticker.of("AAPL");

    // ── Deposit ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Deposit")
    class DepositTests {

        @Test
        @DisplayName("valid deposit has correct type and defaults")
        void validDeposit() {
            var tx = Transaction.createDeposit(PID, Money.of("100.00"));
            assertAll(
                    () -> assertEquals(TransactionType.DEPOSIT, tx.getType()),
                    () -> assertEquals(Money.of("100.00"), tx.getTotalAmount()),
                    () -> assertNull(tx.getTicker(), "deposit has no ticker"),
                    () -> assertEquals(ShareQuantity.ZERO, tx.getQuantity()),
                    () -> assertNull(tx.getUnitPrice(), "deposit has no unit price"),
                    () -> assertEquals(Money.ZERO, tx.getProfit())
            );
        }

        @Test
        @DisplayName("factory method generates id and timestamp")
        void factoryMethod() {
            var tx = Transaction.createDeposit(PID, Money.of("500.00"));
            assertAll(
                    () -> assertNotNull(tx.getId()),
                    () -> assertEquals(PID, tx.getPortfolioId()),
                    () -> assertEquals(Money.of("500.00"), tx.getTotalAmount()),
                    () -> assertNotNull(tx.getCreatedAt())
            );
        }

        @Test
        @DisplayName("rejects non-positive amount")
        void rejectsZeroAmount() {
            Money zero = Money.of("0.00");
            assertThrows(IllegalArgumentException.class,
                    () -> Transaction.createDeposit(PID, zero));
        }

        @Test
        @DisplayName("rejects negative amount")
        void rejectsNegativeAmount() {
            Money negative = Money.of("-10.00");
            assertThrows(IllegalArgumentException.class,
                    () -> Transaction.createDeposit(PID, negative));
        }

        @Test
        @DisplayName("rejects a missing portfolio id")
        void rejectsMissingPortfolioId() {
            Money amount = Money.of("10.00");
            assertThrows(NullPointerException.class,
                    () -> Transaction.createDeposit(null, amount));
        }
    }

    // ── Withdrawal ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("Withdrawal")
    class WithdrawalTests {

        @Test
        @DisplayName("valid withdrawal has correct type and defaults")
        void validWithdrawal() {
            var tx = Transaction.createWithdrawal(PID, Money.of("50.00"));
            assertAll(
                    () -> assertEquals(TransactionType.WITHDRAWAL, tx.getType()),
                    () -> assertNull(tx.getTicker()),
                    () -> assertEquals(ShareQuantity.ZERO, tx.getQuantity())
            );
        }

        @Test
        @DisplayName("factory method generates id and timestamp")
        void factoryMethod() {
            var tx = Transaction.createWithdrawal(PID, Money.of("200.00"));
            assertNotNull(tx.getId());
            assertNotNull(tx.getCreatedAt());
            assertEquals(Money.of("200.00"), tx.getTotalAmount());
        }

        @Test
        @DisplayName("rejects zero amount")
        void rejectsZeroAmount() {
            Money zero = Money.of("0.00");
            assertThrows(IllegalArgumentException.class,
                    () -> Transaction.createWithdrawal(PID, zero));
        }
    }

    // ── Purchase ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Purchase")
    class PurchaseTests {

        @Test
        @DisplayName("valid purchase carries ticker, quantity, unitPrice")
        void validPurchase() {
            var tx = Transaction.createPurchase(PID, AAPL,
                    ShareQuantity.of(10), Price.of("150.00"));
            assertAll(
                    () -> assertEquals(TransactionType.PURCHASE, tx.getType()),
                    () -> assertEquals(AAPL, tx.getTicker()),
                    () -> assertEquals(ShareQuantity.of(10), tx.getQuantity()),
                    () -> assertEquals(Price.of("150.00"), tx.getUnitPrice()),
                    () -> assertEquals(Money.ZERO, tx.getProfit(), "purchase has no profit")
            );
        }

        @Test
        @DisplayName("factory method computes totalAmount from price × quantity")
        void factoryComputesTotalAmount() {
            var tx = Transaction.createPurchase(PID, AAPL,
                    ShareQuantity.of(5), Price.of("200.00"));
            assertEquals(Money.of("1000.00"), tx.getTotalAmount());
        }

        @Test
        @DisplayName("rejects zero quantity")
        void rejectsZeroQuantity() {
            Price unitPrice = Price.of("100.00");
            assertThrows(IllegalArgumentException.class,
                    () -> Transaction.createPurchase(PID, AAPL, ShareQuantity.ZERO, unitPrice));
        }

        @Test
        @DisplayName("rejects a missing ticker")
        void rejectsMissingTicker() {
            ShareQuantity quantity = ShareQuantity.of(1);
            Price unitPrice = Price.of("100.00");
            assertThrows(NullPointerException.class,
                    () -> Transaction.createPurchase(PID, null, quantity, unitPrice));
        }
    }

    // ── Sale ────────────────────────────────────────────────────────────

    @Nested
    @DisplayName("Sale")
    class SaleTests {

        @Test
        @DisplayName("valid sale carries profit")
        void validSale() {
            var tx = Transaction.createSale(PID, AAPL,
                    ShareQuantity.of(5), Price.of("200.00"),
                    Money.of("1000.00"), Money.of("250.00"));
            assertAll(
                    () -> assertEquals(TransactionType.SALE, tx.getType()),
                    () -> assertEquals(Money.of("250.00"), tx.getProfit()),
                    () -> assertEquals(AAPL, tx.getTicker()),
                    () -> assertEquals(Money.of("1000.00"), tx.getTotalAmount())
            );
        }

        @Test
        @DisplayName("rejects zero quantity")
        void rejectsZeroQuantity() {
            Price unitPrice = Price.of("100.00");
            Money totalAmount = Money.of("0.00");
            assertThrows(IllegalArgumentException.class,
                    () -> Transaction.createSale(PID, AAPL,
                            ShareQuantity.ZERO, unitPrice,
                            totalAmount, Money.ZERO));
        }
    }

    // ── One class, four kinds ───────────────────────────────────────────

    @Nested
    @DisplayName("Transaction type")
    class TransactionTypes {

        @Test
        @DisplayName("each factory method records its own type")
        void eachFactoryRecordsItsType() {
            List<Transaction> txs = List.of(
                    Transaction.createDeposit(PID, Money.of("100.00")),
                    Transaction.createWithdrawal(PID, Money.of("50.00")),
                    Transaction.createPurchase(PID, AAPL, ShareQuantity.of(1), Price.of("10.00")),
                    Transaction.createSale(PID, AAPL, ShareQuantity.of(1), Price.of("15.00"),
                            Money.of("15.00"), Money.of("5.00"))
            );

            assertEquals(List.of(TransactionType.DEPOSIT, TransactionType.WITHDRAWAL,
                            TransactionType.PURCHASE, TransactionType.SALE),
                    txs.stream().map(Transaction::getType).toList());
        }

        @Test
        @DisplayName("every transaction gets its own id")
        void everyTransactionGetsItsOwnId() {
            var first = Transaction.createDeposit(PID, Money.of("100.00"));
            var second = Transaction.createDeposit(PID, Money.of("100.00"));

            assertNotEquals(first.getId(), second.getId());
        }
    }
}
