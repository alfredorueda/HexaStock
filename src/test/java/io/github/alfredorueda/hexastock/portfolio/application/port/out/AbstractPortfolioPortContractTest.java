package io.github.alfredorueda.hexastock.portfolio.application.port.out;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.portfolio.domain.Holding;
import io.github.alfredorueda.hexastock.portfolio.domain.HoldingId;
import io.github.alfredorueda.hexastock.portfolio.domain.Lot;
import io.github.alfredorueda.hexastock.portfolio.domain.LotId;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Technology-agnostic contract tests for {@link PortfolioPort}.
 *
 * <p>Every persistence adapter that implements {@code PortfolioPort} (JPA/MySQL,
 * JPA/PostgreSQL, MongoDB, …) must extend this class and supply a concrete,
 * fully-wired {@link #port()} instance. The contract guarantees that all
 * adapters behave identically from the application layer's perspective.</p>
 *
 * <p><strong>No Spring, no framework annotations here.</strong> Subclasses own
 * the infrastructure wiring ({@code @DataJpaTest}, Testcontainers, etc.).</p>
 */
public abstract class AbstractPortfolioPortContractTest {

    protected static final UserId ALICE = UserId.of("user-alice");
    protected static final UserId BOB = UserId.of("user-bob");

    protected static final LocalDateTime NOW = LocalDateTime.of(2025, 6, 15, 10, 0);

    /** Subclasses provide the implementation under test. */
    protected abstract PortfolioPort port();

    // ── Round-trip: create → findById ────────────────────────────────

    @Test
    @SpecificationRef(value = "US-01.AC-1", level = TestLevel.INTEGRATION,
            feature = "create-portfolio.feature")
    @DisplayName("create and retrieve portfolio preserves all scalar fields")
    protected void createAndGetById_roundTrip() {
        Portfolio portfolio = new Portfolio(PortfolioId.of("p-1"), ALICE, "Savings", Money.of(1000), NOW);
        port().createPortfolio(portfolio);

        Optional<Portfolio> result = port().getPortfolioById(PortfolioId.of("p-1"));

        assertThat(result).isPresent();
        Portfolio found = result.get();
        assertThat(found.getId()).isEqualTo(PortfolioId.of("p-1"));
        assertThat(found.getOwner()).isEqualTo(ALICE);
        assertThat(found.getName()).isEqualTo("Savings");
        assertThat(found.getBalance()).isEqualTo(Money.of(1000));
        assertThat(found.getCreatedAt()).isEqualTo(NOW);
    }

    // ── Update via savePortfolio ─────────────────────────────────────

    @Test
    @DisplayName("savePortfolio persists updated balance")
    protected void savePortfolio_updatesBalance() {
        Portfolio portfolio = new Portfolio(PortfolioId.of("p-2"), BOB, "Savings", Money.ZERO, NOW);
        port().createPortfolio(portfolio);

        portfolio.deposit(Money.of(500));
        port().savePortfolio(portfolio);

        Portfolio found = port().getPortfolioById(PortfolioId.of("p-2")).orElseThrow();
        assertThat(found.getBalance()).isEqualTo(Money.of(500));
    }

    // ── getPortfoliosOf ───────────────────────────────────────────────

    @Test
    @SpecificationRef(value = "US-03.AC-1", level = TestLevel.INTEGRATION,
            feature = "list-portfolios.feature")
    @DisplayName("getPortfoliosOf returns every portfolio of the owner and nobody else's")
    protected void getPortfoliosOf_returnsOnlyTheOwners() {
        port().createPortfolio(new Portfolio(PortfolioId.of("p-a"), ALICE, "Savings", Money.ZERO, NOW));
        port().createPortfolio(new Portfolio(PortfolioId.of("p-b"), ALICE, "Trading", Money.ZERO, NOW));
        port().createPortfolio(new Portfolio(PortfolioId.of("p-c"), BOB, "Savings", Money.ZERO, NOW));

        assertThat(port().getPortfoliosOf(ALICE)).extracting(p -> p.getId().value())
                .containsExactlyInAnyOrder("p-a", "p-b");
        assertThat(port().getPortfoliosOf(BOB)).extracting(p -> p.getId().value()).containsExactly("p-c");
        assertThat(port().getPortfoliosOf(UserId.of("user-carol"))).isEmpty();
    }

    // ── Empty result for nonexistent ID ──────────────────────────────

    @Test
    @SpecificationRef(value = "US-02.AC-2", level = TestLevel.INTEGRATION,
            feature = "get-portfolio.feature")
    @DisplayName("getPortfolioById returns empty for nonexistent portfolio")
    protected void getPortfolioById_nonexistent_returnsEmpty() {
        assertThat(port().getPortfolioById(PortfolioId.of("no-such"))).isEmpty();
    }

    // ── Portfolio with holdings and lots ──────────────────────────────

    @Test
    @SpecificationRef(value = "US-06.AC-1", level = TestLevel.INTEGRATION,
            feature = "buy-stocks.feature")
    @DisplayName("round-trip preserves holdings and lots within a portfolio")
    protected void portfolioWithHoldingsAndLots_roundTrip() {
        Portfolio portfolio = new Portfolio(PortfolioId.of("p-h"), ALICE, "Savings", Money.of(5000), NOW);
        Holding holding = new Holding(HoldingId.of("h-1"), Ticker.of("AAPL"));
        Lot lot = new Lot(LotId.of("lot-1"), ShareQuantity.of(10), ShareQuantity.of(10),
                Price.of(150), NOW);
        holding.addLotFromPersistence(lot);
        portfolio.addHolding(holding);
        port().createPortfolio(portfolio);

        Portfolio found = port().getPortfolioById(PortfolioId.of("p-h")).orElseThrow();
        assertThat(found.getHoldings()).hasSize(1);

        Holding foundHolding = found.getHoldings().get(0);
        assertThat(foundHolding.getTicker()).isEqualTo(Ticker.of("AAPL"));
        assertThat(foundHolding.getLots()).hasSize(1);

        Lot foundLot = foundHolding.getLots().get(0);
        assertThat(foundLot.getInitialShares()).isEqualTo(ShareQuantity.of(10));
        assertThat(foundLot.getRemainingShares()).isEqualTo(ShareQuantity.of(10));
        assertThat(foundLot.getUnitPrice()).isEqualTo(Price.of(150));
        assertThat(foundLot.getPurchasedAt()).isEqualTo(NOW);
    }

    @Test
    protected void fifoSurvivesTimestampTiesAndPrecisionLoss() {
        // MongoDB keeps milliseconds. The second pair collapses to a tie there.
        for (int nanos : new int[]{0, 100_000}) {
            Portfolio portfolio = new Portfolio(PortfolioId.of("p" + nanos), ALICE, "FIFO", Money.of(8400), NOW);
            Ticker ticker = Ticker.of("AAPL");
            Holding holding = new Holding(HoldingId.of("h" + nanos), ticker);
            LotId first = LotId.of("z" + nanos);
            LotId second = LotId.of("a" + nanos);
            holding.addLotFromPersistence(new Lot(first, ShareQuantity.of(10), ShareQuantity.of(10), Price.of(100), NOW));
            holding.addLotFromPersistence(new Lot(second, ShareQuantity.of(5), ShareQuantity.of(5), Price.of(120), NOW.plusNanos(nanos)));
            portfolio.addHolding(holding);
            port().createPortfolio(portfolio);

            Portfolio loaded = port().getPortfolioById(portfolio.getId()).orElseThrow();
            assertThat(loaded.getHolding(ticker).getLots()).extracting(Lot::getId).containsExactly(first, second);
            var result = loaded.sell(ticker, ShareQuantity.of(12), Price.of(150));
            assertThat(result.costBasis()).isEqualTo(Money.of("1240.00"));
            assertThat(result.profit()).isEqualTo(Money.of("560.00"));
            port().savePortfolio(loaded);

            Portfolio afterSale = port().getPortfolioById(portfolio.getId()).orElseThrow();
            assertThat(afterSale.getBalance()).isEqualTo(Money.of(10200));
            assertThat(afterSale.getHolding(ticker).getLots()).singleElement().satisfies(lot -> {
                assertThat(lot.getId()).isEqualTo(second);
                assertThat(lot.getRemainingShares()).isEqualTo(ShareQuantity.of(3));
            });
        }
    }
}
