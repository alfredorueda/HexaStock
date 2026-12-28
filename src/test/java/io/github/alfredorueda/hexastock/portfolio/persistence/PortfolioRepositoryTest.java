package io.github.alfredorueda.hexastock.portfolio.persistence;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.domain.Holding;
import io.github.alfredorueda.hexastock.portfolio.domain.Lot;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.SellResult;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * {@link PortfolioRepository} against a real MySQL database.
 *
 * <p>Most tests save a portfolio, then {@link #reload} it: {@code flush()} sends the SQL
 * to MySQL and {@code clear()} empties the persistence context, so the next read
 * really comes from the database and not from memory. This proves that the JPA
 * mappings of the entities, their cascades and the converters of the value objects
 * keep every field.</p>
 */
@DisplayName("PortfolioRepository (Testcontainers MySQL)")
class PortfolioRepositoryTest extends AbstractRepositoryTest {

    private static final Ticker AAPL = Ticker.of("AAPL");
    private static final Ticker GOOG = Ticker.of("GOOG");
    private static final Ticker MSFT = Ticker.of("MSFT");

    @Autowired
    private PortfolioRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    private static Portfolio portfolioWithCash(String ownerName, int cash) {
        Portfolio portfolio = Portfolio.create(ownerName);
        portfolio.deposit(Money.of(cash));
        return portfolio;
    }

    /** Writes everything to MySQL, forgets it, and reads the portfolio again. */
    private Portfolio reload(Portfolio portfolio) {
        entityManager.flush();
        entityManager.clear();
        return repository.findById(portfolio.getId()).orElseThrow();
    }

    /** Changes the purchase time of a lot directly in the database. */
    private void movePurchaseTime(Lot lot, LocalDateTime purchasedAt) {
        entityManager.getEntityManager()
                .createQuery("UPDATE Lot l SET l.purchasedAt = :purchasedAt WHERE l.id = :id")
                .setParameter("purchasedAt", purchasedAt)
                .setParameter("id", lot.getId())
                .executeUpdate();
    }

    // ── Round trip: save → findById ──────────────────────────────────

    @Test
    @SpecificationRef(value = "US-01.AC-1", level = TestLevel.INTEGRATION,
            feature = "create-portfolio.feature")
    @DisplayName("create and retrieve portfolio preserves all scalar fields")
    void createAndGetById_roundTrip() {
        Portfolio portfolio = portfolioWithCash("Alice", 1000);
        repository.save(portfolio);

        Portfolio found = reload(portfolio);

        assertThat(found).isNotSameAs(portfolio);
        assertThat(found.getId()).isEqualTo(portfolio.getId());
        assertThat(found.getOwnerName()).isEqualTo("Alice");
        assertThat(found.getBalance()).isEqualTo(Money.of(1000));
        // MySQL keeps microseconds; Java may have more digits, so compare with a margin.
        assertThat(found.getCreatedAt()).isCloseTo(portfolio.getCreatedAt(), within(1, ChronoUnit.MILLIS));
    }

    // ── Update without save(): dirty checking ────────────────────────

    @Test
    @DisplayName("a change to a loaded portfolio is written without calling save")
    void loadedPortfolio_changesAreWrittenAtFlush() {
        Portfolio portfolio = Portfolio.create("Bob");
        repository.save(portfolio);
        Portfolio loaded = reload(portfolio);

        loaded.deposit(Money.of(500));   // no repository.save(loaded) here

        Portfolio found = reload(loaded);
        assertThat(found.getBalance()).isEqualTo(Money.of(500));
    }

    // ── findAll ──────────────────────────────────────────────────────

    @Test
    @SpecificationRef(value = "US-03.AC-1", level = TestLevel.INTEGRATION,
            feature = "list-portfolios.feature")
    @DisplayName("findAll returns all saved portfolios")
    void getAllPortfolios_returnsAll() {
        Portfolio alice = repository.save(Portfolio.create("Alice"));
        Portfolio bob = repository.save(Portfolio.create("Bob"));
        entityManager.flush();
        entityManager.clear();

        List<Portfolio> all = repository.findAll();
        assertThat(all).hasSize(2);
        assertThat(all).extracting(Portfolio::getId).containsExactlyInAnyOrder(alice.getId(), bob.getId());
    }

    // ── Empty result for nonexistent ID ──────────────────────────────

    @Test
    @SpecificationRef(value = "US-02.AC-2", level = TestLevel.INTEGRATION,
            feature = "get-portfolio.feature")
    @DisplayName("findById returns empty for nonexistent portfolio")
    void getPortfolioById_nonexistent_returnsEmpty() {
        assertThat(repository.findById("no-such")).isEmpty();
    }

    // ── Holdings and lots come along by cascade ──────────────────────

    @Test
    @SpecificationRef(value = "US-06.AC-1", level = TestLevel.INTEGRATION,
            feature = "buy-stocks.feature")
    @DisplayName("round-trip preserves holdings and lots within a portfolio")
    void portfolioWithHoldingsAndLots_roundTrip() {
        Portfolio portfolio = portfolioWithCash("Carol", 5000);
        portfolio.buy(AAPL, ShareQuantity.of(10), Price.of(150));
        repository.save(portfolio);

        Portfolio found = reload(portfolio);
        assertThat(found.getBalance()).isEqualTo(Money.of(3500));
        assertThat(found.getHoldings()).hasSize(1);

        Holding foundHolding = found.getHoldings().get(0);
        assertThat(foundHolding.getTicker()).isEqualTo(AAPL);
        assertThat(foundHolding.getLots()).hasSize(1);

        Lot foundLot = foundHolding.getLots().get(0);
        assertThat(foundLot.getInitialShares()).isEqualTo(ShareQuantity.of(10));
        assertThat(foundLot.getRemainingShares()).isEqualTo(ShareQuantity.of(10));
        assertThat(foundLot.getUnitPrice()).isEqualTo(Price.of(150));
    }

    @Test
    @DisplayName("round-trip preserves multiple holdings with multiple lots (exercises @BatchSize)")
    void multipleHoldingsAndLots_roundTrip() {
        Portfolio portfolio = portfolioWithCash("BatchTest", 50000);

        // AAPL: 2 lots
        portfolio.buy(AAPL, ShareQuantity.of(10), Price.of(150));
        portfolio.buy(AAPL, ShareQuantity.of(5), Price.of(155));

        // GOOG: 2 lots
        portfolio.buy(GOOG, ShareQuantity.of(20), Price.of(180));
        portfolio.buy(GOOG, ShareQuantity.of(8), Price.of(185));

        // MSFT: 1 lot
        portfolio.buy(MSFT, ShareQuantity.of(15), Price.of(420));

        repository.save(portfolio);

        Portfolio found = reload(portfolio);
        assertThat(found.getHoldings()).hasSize(3);

        // Verify each holding's lots are fully loaded
        Holding foundAapl = found.getHolding(AAPL);
        assertThat(foundAapl.getLots()).hasSize(2);
        assertThat(foundAapl.getTotalShares()).isEqualTo(ShareQuantity.of(15));

        Holding foundGoog = found.getHolding(GOOG);
        assertThat(foundGoog.getLots()).hasSize(2);
        assertThat(foundGoog.getTotalShares()).isEqualTo(ShareQuantity.of(28));

        Holding foundMsft = found.getHolding(MSFT);
        assertThat(foundMsft.getLots()).hasSize(1);
        assertThat(foundMsft.getTotalShares()).isEqualTo(ShareQuantity.of(15));
    }

    @Test
    @DisplayName("a sold-out holding is kept and its empty lots are deleted (orphan removal)")
    void soldOutHolding_isKeptWithoutLots() {
        Portfolio portfolio = portfolioWithCash("Erin", 5000);
        portfolio.buy(AAPL, ShareQuantity.of(10), Price.of(100));
        repository.save(portfolio);
        Portfolio loaded = reload(portfolio);

        loaded.sell(AAPL, ShareQuantity.of(10), Price.of(120));

        Portfolio found = reload(loaded);
        assertThat(found.getBalance()).isEqualTo(Money.of(5200));
        assertThat(found.getHolding(AAPL).getLots()).isEmpty();
        assertThat(found.getHolding(AAPL).getTotalShares()).isEqualTo(ShareQuantity.ZERO);
        Long lotRows = entityManager.getEntityManager()
                .createQuery("SELECT COUNT(l) FROM Lot l", Long.class)
                .getSingleResult();
        assertThat(lotRows).isZero();
    }

    // ── FIFO order when lots are loaded (@OrderBy) ───────────────────
    //
    // The domain always adds a new lot at the end, so lots in memory are in FIFO order.
    // A database, however, returns rows in no particular order unless the query says
    // so. Holding.lots has @OrderBy("purchasedAt ASC, purchaseOrder ASC") for that. To prove it, these
    // tests change the purchase times in the database so that the oldest lot is no
    // longer the first one that was saved.

    @Test
    @DisplayName("lots are loaded oldest first, whatever order they were saved in")
    void lotsAreLoadedInFifoOrder() {
        var t1 = LocalDateTime.of(2025, 1, 1, 10, 0);
        var t2 = LocalDateTime.of(2025, 1, 2, 10, 0);
        var t3 = LocalDateTime.of(2025, 1, 3, 10, 0);

        Portfolio portfolio = portfolioWithCash("Dave", 10000);
        portfolio.buy(GOOG, ShareQuantity.of(5), Price.of(100));
        portfolio.buy(GOOG, ShareQuantity.of(3), Price.of(120));
        portfolio.buy(GOOG, ShareQuantity.of(7), Price.of(90));
        repository.save(portfolio);
        entityManager.flush();

        // Reverse-ish order in the database: the second purchase becomes the oldest.
        List<Lot> saved = portfolio.getHolding(GOOG).getLots();
        movePurchaseTime(saved.get(0), t3);
        movePurchaseTime(saved.get(1), t1);
        movePurchaseTime(saved.get(2), t2);

        List<Lot> lots = reload(portfolio).getHolding(GOOG).getLots();

        assertThat(lots).extracting(Lot::getPurchasedAt).containsExactly(t1, t2, t3);
        assertThat(lots).extracting(Lot::getUnitPrice)
                .containsExactly(Price.of(120), Price.of(90), Price.of(100));
    }

    @Test
    @DisplayName("a FIFO sale after loading consumes the oldest lot first")
    void fifoSaleAfterLoadingConsumesOldestLot() {
        var t1 = LocalDateTime.of(2025, 1, 1, 10, 0);
        var t2 = LocalDateTime.of(2025, 1, 2, 10, 0);

        Portfolio portfolio = portfolioWithCash("Frank", 10000);
        portfolio.buy(AAPL, ShareQuantity.of(5), Price.of(120));    // saved first...
        portfolio.buy(AAPL, ShareQuantity.of(10), Price.of(100));
        repository.save(portfolio);
        entityManager.flush();

        List<Lot> saved = portfolio.getHolding(AAPL).getLots();
        movePurchaseTime(saved.get(0), t2);                          // ...but bought later
        movePurchaseTime(saved.get(1), t1);

        Portfolio loaded = reload(portfolio);

        // Sell 8 shares — FIFO should consume from t1 (price 100) first
        SellResult result = loaded.sell(AAPL, ShareQuantity.of(8), Price.of(150));

        // Cost basis: 8 × 100 = 800 (all from the oldest lot)
        assertThat(result.costBasis()).isEqualTo(Money.of("800.00"));
        // Proceeds: 8 × 150 = 1200
        assertThat(result.proceeds()).isEqualTo(Money.of("1200.00"));
        // Profit: 1200 - 800 = 400
        assertThat(result.profit()).isEqualTo(Money.of("400.00"));
    }

    @Test
    void sameTimePurchasesKeepTheirOrderAcrossSeparateSaves() {
        var time = LocalDateTime.of(2025, 6, 15, 10, 0);
        Portfolio portfolio = portfolioWithCash("Alice", 10000);
        portfolio.buy(AAPL, ShareQuantity.of(10), Price.of(100));
        // Reverse lexical order makes a mistaken ID tie-breaker observable.
        ReflectionTestUtils.setField(portfolio.getHolding(AAPL).getLots().getFirst(), "id", "z-first");
        repository.save(portfolio);
        Portfolio afterFirst = reload(portfolio);
        afterFirst.buy(AAPL, ShareQuantity.of(5), Price.of(120));
        ReflectionTestUtils.setField(afterFirst.getHolding(AAPL).getLots().getLast(), "id", "a-second");
        entityManager.flush();
        for (Lot lot : afterFirst.getHolding(AAPL).getLots()) {
            movePurchaseTime(lot, time);
        }

        Portfolio loaded = reload(afterFirst);
        SellResult result = loaded.sell(AAPL, ShareQuantity.of(12), Price.of(150));
        assertThat(result.costBasis()).isEqualTo(Money.of("1240.00"));
        assertThat(result.profit()).isEqualTo(Money.of("560.00"));
        assertThat(reload(loaded).getHolding(AAPL).getLots()).singleElement().satisfies(lot -> {
            assertThat(lot.getId()).isEqualTo("a-second");
            assertThat(lot.getRemainingShares()).isEqualTo(ShareQuantity.of(3));
            assertThat(lot.getUnitPrice()).isEqualTo(Price.of(120));
        });
    }
}
