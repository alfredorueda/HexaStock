package io.github.alfredorueda.hexastock.portfolio.application.port.out;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.DepositTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.PurchaseTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.SaleTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.TransactionId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Technology-agnostic contract tests for {@link TransactionPort}.
 *
 * <p>Every persistence adapter that implements {@code TransactionPort}
 * must extend this class and supply a concrete {@link #port()} instance.
 * The exact same assertions run against JPA/MySQL, MongoDB, etc.</p>
 */
public abstract class AbstractTransactionPortContractTest {

    protected static final PortfolioId PID = PortfolioId.of("p-1");
    protected static final LocalDateTime NOW = LocalDateTime.of(2025, 6, 15, 10, 0);

    /** Subclasses provide the implementation under test. */
    protected abstract TransactionPort port();

    // ── Deposit round-trip ───────────────────────────────────────────

    @Test
    @SpecificationRef(value = "US-08.AC-1", level = TestLevel.INTEGRATION,
            feature = "get-transaction-history.feature")
    @DisplayName("save and retrieve deposit transaction preserves all fields")
    protected void depositRoundTrip() {
        DepositTransaction tx = new DepositTransaction(
                TransactionId.of("tx-d"), PID, Money.of(500), NOW);
        port().save(tx);

        // Transactions are records, so equality compares every field, the date included.
        assertThat(port().getTransactionsByPortfolioId(PID)).containsExactly(tx);
    }

    // ── Purchase round-trip ──────────────────────────────────────────

    @Test
    @DisplayName("save and retrieve purchase transaction preserves all fields")
    protected void purchaseRoundTrip() {
        PurchaseTransaction tx = new PurchaseTransaction(
                TransactionId.of("tx-p"), PID,
                Ticker.of("AAPL"), ShareQuantity.positive(10),
                Price.of(150), Money.of(1500), NOW);
        port().save(tx);

        assertThat(port().getTransactionsByPortfolioId(PID)).containsExactly(tx);
    }

    // ── Sale round-trip ──────────────────────────────────────────────

    @Test
    @SpecificationRef(value = "US-08.AC-1", level = TestLevel.INTEGRATION,
            feature = "get-transaction-history.feature")
    @DisplayName("save and retrieve sale transaction preserves all fields")
    protected void saleRoundTrip() {
        SaleTransaction tx = new SaleTransaction(
                TransactionId.of("tx-s"), PID,
                Ticker.of("MSFT"), ShareQuantity.positive(5),
                Price.of(300), Money.of(1500), Money.of(250), NOW);
        port().save(tx);

        assertThat(port().getTransactionsByPortfolioId(PID)).containsExactly(tx);
    }

    // ── Only the transactions of that portfolio ─────────────────────

    @Test
    @DisplayName("getTransactionsByPortfolioId returns nothing from another portfolio")
    protected void otherPortfolio_isLeftOut() {
        DepositTransaction mine = new DepositTransaction(
                TransactionId.of("tx-mine"), PID, Money.of(500), NOW);
        DepositTransaction other = new DepositTransaction(
                TransactionId.of("tx-other"), PortfolioId.of("p-2"), Money.of(900), NOW);
        port().save(mine);
        port().save(other);

        assertThat(port().getTransactionsByPortfolioId(PID)).containsExactly(mine);
    }

    // ── Empty list for unknown portfolio ────────────────────────────

    @Test
    @DisplayName("getTransactionsByPortfolioId returns empty list for unknown portfolio")
    protected void unknownPortfolio_returnsEmptyList() {
        assertThat(port().getTransactionsByPortfolioId(PortfolioId.of("unknown")))
                .isEmpty();
    }
}
