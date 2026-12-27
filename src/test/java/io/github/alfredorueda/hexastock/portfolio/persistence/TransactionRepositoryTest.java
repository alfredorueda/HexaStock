package io.github.alfredorueda.hexastock.portfolio.persistence;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.domain.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.TransactionType;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link TransactionRepository} against a real MySQL database.
 *
 * <p>The four kinds of transaction live in one table ({@code portfolio_transaction}),
 * told apart by the {@code type} column. Deposits and withdrawals leave the stock
 * columns empty, so these tests also check that the converters read {@code NULL}
 * back as {@code null}.</p>
 */
@DisplayName("TransactionRepository (Testcontainers MySQL)")
class TransactionRepositoryTest extends AbstractRepositoryTest {

    private static final String PID = "p-1";

    @Autowired
    private TransactionRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    /** Writes everything to MySQL, forgets it, and reads the transactions of {@link #PID}. */
    private List<Transaction> reloadTransactionsOfPid() {
        entityManager.flush();
        entityManager.clear();
        return repository.findByPortfolioId(PID);
    }

    // ── Deposit round-trip ───────────────────────────────────────────

    @Test
    @SpecificationRef(value = "US-08.AC-1", level = TestLevel.INTEGRATION,
            feature = "get-transaction-history.feature")
    @DisplayName("save and retrieve deposit transaction preserves all fields")
    void depositRoundTrip() {
        repository.save(Transaction.createDeposit(PID, Money.of(500)));

        List<Transaction> txs = reloadTransactionsOfPid();
        assertThat(txs).hasSize(1);

        Transaction found = txs.get(0);
        assertThat(found.getType()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(found.getTotalAmount()).isEqualTo(Money.of(500));
        assertThat(found.getTicker()).isNull();
        assertThat(found.getUnitPrice()).isNull();
        assertThat(found.getQuantity()).isEqualTo(ShareQuantity.ZERO);
        assertThat(found.getProfit()).isEqualTo(Money.ZERO);
    }

    @Test
    @DisplayName("save and retrieve withdrawal transaction preserves all fields")
    void withdrawalRoundTrip() {
        repository.save(Transaction.createWithdrawal(PID, Money.of(200)));

        Transaction found = reloadTransactionsOfPid().get(0);
        assertThat(found.getType()).isEqualTo(TransactionType.WITHDRAWAL);
        assertThat(found.getTotalAmount()).isEqualTo(Money.of(200));
        assertThat(found.getTicker()).isNull();
    }

    // ── Purchase round-trip ──────────────────────────────────────────

    @Test
    @DisplayName("save and retrieve purchase transaction preserves stock fields")
    void purchaseRoundTrip() {
        repository.save(Transaction.createPurchase(PID,
                Ticker.of("AAPL"), ShareQuantity.positive(10), Price.of(150)));

        List<Transaction> txs = reloadTransactionsOfPid();
        assertThat(txs).hasSize(1);

        Transaction found = txs.get(0);
        assertThat(found.getType()).isEqualTo(TransactionType.PURCHASE);
        assertThat(found.getTicker()).isEqualTo(Ticker.of("AAPL"));
        assertThat(found.getQuantity()).isEqualTo(ShareQuantity.of(10));
        assertThat(found.getUnitPrice()).isEqualTo(Price.of(150));
        assertThat(found.getTotalAmount()).isEqualTo(Money.of(1500));
    }

    // ── Sale round-trip ──────────────────────────────────────────────

    @Test
    @SpecificationRef(value = "US-07.FIFO-1", level = TestLevel.INTEGRATION,
            feature = "sell-stocks.feature")
    @DisplayName("save and retrieve sale transaction preserves profit")
    void saleRoundTrip() {
        repository.save(Transaction.createSale(PID,
                Ticker.of("MSFT"), ShareQuantity.positive(5),
                Price.of(300), Money.of(1500), Money.of(250)));

        List<Transaction> txs = reloadTransactionsOfPid();
        assertThat(txs).hasSize(1);

        Transaction found = txs.get(0);
        assertThat(found.getType()).isEqualTo(TransactionType.SALE);
        assertThat(found.getTotalAmount()).isEqualTo(Money.of(1500));
        assertThat(found.getProfit()).isEqualTo(Money.of(250));
    }

    // ── Query by portfolio ───────────────────────────────────────────

    @Test
    @DisplayName("findByPortfolioId returns only the transactions of that portfolio")
    void findByPortfolioId_returnsOnlyThatPortfolio() {
        repository.save(Transaction.createDeposit(PID, Money.of(500)));
        repository.save(Transaction.createWithdrawal(PID, Money.of(100)));
        repository.save(Transaction.createDeposit("p-2", Money.of(999)));

        List<Transaction> txs = reloadTransactionsOfPid();

        assertThat(txs).hasSize(2);
        assertThat(txs).extracting(Transaction::getPortfolioId).containsOnly(PID);
        assertThat(txs).extracting(Transaction::getType)
                .containsExactlyInAnyOrder(TransactionType.DEPOSIT, TransactionType.WITHDRAWAL);
    }

    // ── Empty list for unknown portfolio ────────────────────────────

    @Test
    @DisplayName("findByPortfolioId returns empty list for unknown portfolio")
    void unknownPortfolio_returnsEmptyList() {
        assertThat(repository.findByPortfolioId("unknown")).isEmpty();
    }
}
