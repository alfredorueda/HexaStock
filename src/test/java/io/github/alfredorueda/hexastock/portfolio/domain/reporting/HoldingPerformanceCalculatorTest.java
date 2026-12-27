package io.github.alfredorueda.hexastock.portfolio.domain.reporting;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.domain.HoldingNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive unit tests for {@link HoldingPerformanceCalculator}.
 *
 * <p>The calculator is a pure domain service with no I/O — every test builds
 * its inputs in memory and asserts against the returned {@link HoldingPerformance}
 * list.  When there are several results, each one is found by its ticker, so the
 * order of the list does not matter.</p>
 *
 * <h3>Why only some tests carry {@code @SpecificationRef}</h3>
 *
 * <p>This project aligns Gherkin scenarios, domain unit tests and integration
 * tests through {@link SpecificationRef}.  Gherkin scenarios describe
 * <em>user-visible behavior exposed by the REST API</em> (see
 * {@code doc/features/get-holdings-performance.feature}, US-09).  Only the
 * tests that directly validate those scenarios are annotated:</p>
 * <ul>
 *   <li>{@code US-09.AC-1} — portfolio with holdings returns performance</li>
 *   <li>{@code US-09.AC-2} — empty portfolio returns an empty list</li>
 * </ul>
 *
 * <p>The remaining tests in this class intentionally have <strong>no</strong>
 * {@code @SpecificationRef}.  They verify <em>internal domain correctness and
 * safety guarantees</em> of the calculator that go beyond what the Gherkin
 * scenarios express — for example:</p>
 * <ul>
 *   <li>Weighted-average price rounding (HALF_UP edge cases)</li>
 *   <li>FIFO lot consumption across multiple purchase lots</li>
 *   <li>Graceful handling of missing live prices</li>
 *   <li>Defensive behavior when a holding is absent from the portfolio</li>
 *   <li>Immutability of returned collections</li>
 *   <li>Correctness over large deterministic datasets</li>
 *   <li>Filtering of deposit/withdrawal transactions (null ticker)</li>
 * </ul>
 *
 * <p>These are implementation-level invariants of the domain model, not
 * separate functional requirements expressed in Gherkin.  Annotating them
 * with {@code @SpecificationRef} would blur the boundary between
 * specification-level acceptance criteria and technical validation.</p>
 */
@Tag("fast")
@DisplayName("HoldingPerformanceCalculator")
class HoldingPerformanceCalculatorTest {

    private static final UserId ALICE = UserId.of("user-alice");

    private HoldingPerformanceCalculator calculator;

    // ── Reusable tickers ────────────────────────────────────────────────
    private static final Ticker AAPL = Ticker.of("AAPL");
    private static final Ticker MSFT = Ticker.of("MSFT");
    private static final Ticker AMZN = Ticker.of("AMZN");

    @BeforeEach
    void setUp() {
        calculator = new HoldingPerformanceCalculator();
    }

    // ────────────────────────────────────────────────────────────────────
    //  Helpers — keep test bodies focused on the scenario, not plumbing
    // ────────────────────────────────────────────────────────────────────

    /** Shorthand for creating a portfolio with enough cash for any test. */
    private static Portfolio portfolioWithCash(String cash) {
        var p = Portfolio.create(ALICE, "Savings");
        p.deposit(Money.of(cash));
        return p;
    }

    /** Creates a current-price map entry. */
    private static Price livePrice(String price) {
        return Price.of(price);
    }

    /** Finds a HoldingPerformance by ticker in the result list (order-independent). */
    private static HoldingPerformance findByTicker(List<HoldingPerformance> results, String ticker) {
        return results.stream()
                .filter(h -> h.ticker().equals(ticker))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No result for ticker " + ticker));
    }

    /** Scales a string to 2-decimal BigDecimal for assertion comparisons. */
    private static BigDecimal bd(String value) {
        return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
    }

    // ====================================================================
    //  1. Empty / no-transaction scenarios
    //     • emptyPortfolioNoTransactions  → Gherkin US-09.AC-2
    //     • onlyDepositsAndWithdrawals    → domain: deposit/withdraw filtering
    // ====================================================================

    @Nested
    @DisplayName("When there are no transactions")
    class NoTransactions {

        @Test
        @DisplayName("should return empty list for empty portfolio with no transactions")
        @SpecificationRef(value = "US-09.AC-2", level = TestLevel.DOMAIN, feature = "get-holdings-performance.feature")
        void emptyPortfolioNoTransactions() {
            var portfolio = Portfolio.create(ALICE, "Savings");
            var result = calculator.getHoldingsPerformance(
                    portfolio, List.of(), Map.of());

            assertTrue(result.isEmpty());
        }

        @Test
        @DisplayName("should skip deposit/withdrawal transactions (null ticker)")
        void onlyDepositsAndWithdrawals() {
            var portfolio = portfolioWithCash("5000.00");
            var txs = List.of(
                    Transaction.createDeposit(portfolio.getId(), Money.of("3000.00")),
                    Transaction.createWithdrawal(portfolio.getId(), Money.of("500.00"))
            );

            var result = calculator.getHoldingsPerformance(
                    portfolio, txs, Map.of());

            assertTrue(result.isEmpty(),
                    "Deposits/withdrawals have null ticker and must be silently skipped");
        }
    }

    // ====================================================================
    //  2. Only BUY transactions
    //     • singlePurchase               → Gherkin US-09.AC-1
    //     • multiplePurchasesSameTicker   → domain: weighted-average elaboration
    // ====================================================================

    @Nested
    @DisplayName("When there are only BUY transactions")
    class OnlyBuys {

        @Test
        @DisplayName("single purchase — basic metrics")
        @SpecificationRef(value = "US-09.AC-1", level = TestLevel.DOMAIN, feature = "get-holdings-performance.feature")
        void singlePurchase() {
            var portfolio = portfolioWithCash("5000.00");
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));

            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), AAPL,
                            ShareQuantity.of(10), Price.of("100.00"))
            );
            var prices = Map.of(AAPL, livePrice("110.00"));

            var result = calculator.getHoldingsPerformance(portfolio, txs, prices);

            assertEquals(1, result.size());
            var h = result.getFirst();

            assertAll("single purchase metrics",
                    () -> assertEquals("AAPL", h.ticker()),
                    () -> assertEquals(new BigDecimal("10"), h.quantity()),
                    () -> assertEquals(new BigDecimal("10"), h.remaining()),
                    () -> assertEquals(bd("100.00"), h.averagePurchasePrice()),
                    () -> assertEquals(bd("110.00"), h.currentPrice()),
                    () -> assertEquals(bd("100.00"), h.unrealizedGain()),   // (110-100)*10
                    () -> assertEquals(bd("0.00"), h.realizedGain())
            );
        }

        @Test
        @DisplayName("multiple purchases of the same ticker — weighted average price")
        void multiplePurchasesSameTicker() {
            var portfolio = portfolioWithCash("10000.00");
            portfolio.buy(MSFT, ShareQuantity.of(10), Price.of("100.00"));
            portfolio.buy(MSFT, ShareQuantity.of(5), Price.of("120.00"));

            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), MSFT,
                            ShareQuantity.of(10), Price.of("100.00")),
                    Transaction.createPurchase(portfolio.getId(), MSFT,
                            ShareQuantity.of(5), Price.of("120.00"))
            );
            var prices = Map.of(MSFT, livePrice("115.00"));

            var result = calculator.getHoldingsPerformance(portfolio, txs, prices);
            var h = result.getFirst();

            // avgPrice = (10*100 + 5*120) / 15 = 1600/15 = 106.67
            assertAll("weighted average",
                    () -> assertEquals(new BigDecimal("15"), h.quantity()),
                    () -> assertEquals(new BigDecimal("15"), h.remaining()),
                    () -> assertEquals(bd("106.67"), h.averagePurchasePrice())
            );
        }
    }

    // ====================================================================
    //  3. BUY + partial SELL  (domain: FIFO lot consumption)
    // ====================================================================

    @Nested
    @DisplayName("When there are BUY and partial SELL transactions")
    class BuyAndPartialSell {

        @Test
        @DisplayName("partial sell — remaining shares and realized gain")
        void partialSell() {
            var portfolio = portfolioWithCash("5000.00");
            portfolio.buy(MSFT, ShareQuantity.of(10), Price.of("100.00"));
            portfolio.buy(MSFT, ShareQuantity.of(5), Price.of("120.00"));

            var sellResult = portfolio.sell(MSFT, ShareQuantity.of(8), Price.of("110.00"));

            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), MSFT,
                            ShareQuantity.of(10), Price.of("100.00")),
                    Transaction.createPurchase(portfolio.getId(), MSFT,
                            ShareQuantity.of(5), Price.of("120.00")),
                    Transaction.createSale(portfolio.getId(), MSFT,
                            ShareQuantity.of(8), Price.of("110.00"),
                            sellResult.proceeds(), sellResult.profit())
            );
            var prices = Map.of(MSFT, livePrice("120.00"));

            var result = calculator.getHoldingsPerformance(portfolio, txs, prices);
            var h = result.getFirst();

            assertAll("partial sell",
                    () -> assertEquals(new BigDecimal("15"), h.quantity(),   "total bought"),
                    () -> assertEquals(new BigDecimal("7"), h.remaining(),   "15 - 8 = 7"),
                    () -> assertEquals(bd("106.67"), h.averagePurchasePrice()),
                    () -> assertEquals(bd("120.00"), h.currentPrice()),
                    // FIFO sell: 8 shares from lot@100 → cost=800, proceeds=880, profit=80
                    () -> assertEquals(bd("80.00"), h.realizedGain())
            );
        }

        @Test
        @DisplayName("cross-lot FIFO sell — spanning multiple purchase lots")
        void crossLotFifoSell() {
            var portfolio = portfolioWithCash("20000.00");
            portfolio.buy(AMZN, ShareQuantity.of(10), Price.of("100.00"));
            portfolio.buy(AMZN, ShareQuantity.of(15), Price.of("120.00"));
            portfolio.buy(AMZN, ShareQuantity.of(5), Price.of("140.00"));

            // Sell 22 shares @ 150 — FIFO: 10@100 + 12@120
            var sellResult = portfolio.sell(AMZN, ShareQuantity.of(22), Price.of("150.00"));

            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), AMZN,
                            ShareQuantity.of(10), Price.of("100.00")),
                    Transaction.createPurchase(portfolio.getId(), AMZN,
                            ShareQuantity.of(15), Price.of("120.00")),
                    Transaction.createPurchase(portfolio.getId(), AMZN,
                            ShareQuantity.of(5), Price.of("140.00")),
                    Transaction.createSale(portfolio.getId(), AMZN,
                            ShareQuantity.of(22), Price.of("150.00"),
                            sellResult.proceeds(), sellResult.profit())
            );
            var prices = Map.of(AMZN, livePrice("150.00"));

            var result = calculator.getHoldingsPerformance(portfolio, txs, prices);
            var h = result.getFirst();

            // costBasis = 10*100 + 12*120 = 1000 + 1440 = 2440
            // proceeds  = 22*150 = 3300
            // profit    = 3300 - 2440 = 860
            assertAll("cross-lot FIFO",
                    () -> assertEquals(new BigDecimal("30"), h.quantity()),
                    () -> assertEquals(new BigDecimal("8"), h.remaining()),
                    () -> assertEquals(bd("116.67"), h.averagePurchasePrice()),
                    () -> assertEquals(bd("860.00"), h.realizedGain())
            );
        }
    }

    // ====================================================================
    //  4. Full close (BUY + SELL everything)  (domain: zero-remaining edge case)
    // ====================================================================

    @Nested
    @DisplayName("When position is fully closed")
    class FullClose {

        @Test
        @DisplayName("full sell — remaining = 0, unrealized gain = 0")
        void fullSell() {
            var portfolio = portfolioWithCash("5000.00");
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));
            var sellResult = portfolio.sell(AAPL, ShareQuantity.of(10), Price.of("130.00"));

            // After full sell the holding's lots are empty → getTotalShares() == 0.
            // The holding itself stays in the portfolio, with no lots.
            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), AAPL,
                            ShareQuantity.of(10), Price.of("100.00")),
                    Transaction.createSale(portfolio.getId(), AAPL,
                            ShareQuantity.of(10), Price.of("130.00"),
                            sellResult.proceeds(), sellResult.profit())
            );
            var prices = Map.of(AAPL, livePrice("130.00"));

            var result = calculator.getHoldingsPerformance(portfolio, txs, prices);
            var h = result.getFirst();

            assertAll("fully closed position",
                    () -> assertEquals(new BigDecimal("10"), h.quantity()),
                    () -> assertEquals(new BigDecimal("0"), h.remaining()),
                    () -> assertEquals(bd("100.00"), h.averagePurchasePrice()),
                    () -> assertEquals(bd("0.00"), h.unrealizedGain()),
                    () -> assertEquals(bd("300.00"), h.realizedGain())   // (130-100)*10
            );
        }
    }

    // ====================================================================
    //  5. Multiple tickers in one call  (domain: per-ticker isolation)
    // ====================================================================

    @Nested
    @DisplayName("When multiple tickers exist")
    class MultipleTickers {

        @Test
        @DisplayName("two tickers with mixed buy/sell — independent metrics")
        void twoTickers() {
            var portfolio = portfolioWithCash("50000.00");

            // AAPL: buy 10 @ 150
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("150.00"));
            // MSFT: buy 20 @ 300, sell 5 @ 350
            portfolio.buy(MSFT, ShareQuantity.of(20), Price.of("300.00"));
            var msftSell = portfolio.sell(MSFT, ShareQuantity.of(5), Price.of("350.00"));

            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), AAPL,
                            ShareQuantity.of(10), Price.of("150.00")),
                    Transaction.createPurchase(portfolio.getId(), MSFT,
                            ShareQuantity.of(20), Price.of("300.00")),
                    Transaction.createSale(portfolio.getId(), MSFT,
                            ShareQuantity.of(5), Price.of("350.00"),
                            msftSell.proceeds(), msftSell.profit())
            );
            var prices = Map.of(
                    AAPL, livePrice("160.00"),
                    MSFT, livePrice("320.00")
            );

            var result = calculator.getHoldingsPerformance(portfolio, txs, prices);
            assertEquals(2, result.size());

            var aapl = findByTicker(result, "AAPL");
            var msft = findByTicker(result, "MSFT");

            assertAll("AAPL metrics",
                    () -> assertEquals(new BigDecimal("10"), aapl.quantity()),
                    () -> assertEquals(new BigDecimal("10"), aapl.remaining()),
                    () -> assertEquals(bd("150.00"), aapl.averagePurchasePrice()),
                    () -> assertEquals(bd("160.00"), aapl.currentPrice()),
                    () -> assertEquals(bd("100.00"), aapl.unrealizedGain()),
                    () -> assertEquals(bd("0.00"), aapl.realizedGain())
            );

            assertAll("MSFT metrics",
                    () -> assertEquals(new BigDecimal("20"), msft.quantity()),
                    () -> assertEquals(new BigDecimal("15"), msft.remaining()),
                    () -> assertEquals(bd("300.00"), msft.averagePurchasePrice()),
                    () -> assertEquals(bd("320.00"), msft.currentPrice()),
                    // unrealized: (320-300)*15 = 300
                    () -> assertEquals(bd("300.00"), msft.unrealizedGain()),
                    // realized: (350-300)*5 = 250
                    () -> assertEquals(bd("250.00"), msft.realizedGain())
            );
        }
    }

    // ====================================================================
    //  6. Rounding edge cases  (domain: arithmetic precision guarantees)
    // ====================================================================

    @Nested
    @DisplayName("Rounding edge cases")
    class RoundingEdgeCases {

        @ParameterizedTest(name = "buy {0}×${1} + {2}×${3} → avg ${4}")
        @MethodSource("averagePriceProvider")
        @DisplayName("average purchase price rounding")
        void averagePriceRounding(int qty1, String price1,
                                  int qty2, String price2,
                                  String expectedAvg) {
            var portfolio = portfolioWithCash("999999.00");
            portfolio.buy(AAPL, ShareQuantity.of(qty1), Price.of(price1));
            portfolio.buy(AAPL, ShareQuantity.of(qty2), Price.of(price2));

            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), AAPL,
                            ShareQuantity.of(qty1), Price.of(price1)),
                    Transaction.createPurchase(portfolio.getId(), AAPL,
                            ShareQuantity.of(qty2), Price.of(price2))
            );
            var prices = Map.of(AAPL, livePrice(price1)); // price irrelevant here

            var result = calculator.getHoldingsPerformance(portfolio, txs, prices);
            assertEquals(bd(expectedAvg), result.getFirst().averagePurchasePrice());
        }

        static Stream<Arguments> averagePriceProvider() {
            return Stream.of(
                    //  qty1, price1,   qty2, price2,   expectedAvg
                    // 1600/15 = 106.6666… → 106.67 (HALF_UP)
                    Arguments.of(10, "100.00", 5, "120.00", "106.67"),
                    // 3500/30 = 116.6666… → 116.67
                    Arguments.of(10, "100.00", 20, "125.00", "116.67"),
                    // 3*33.33 + 7*66.67 = 99.99 + 466.69 = 566.68 / 10 = 56.668 → 56.67
                    Arguments.of(3, "33.33", 7, "66.67", "56.67"),
                    // 200.01/2 = 100.005 → 100.01 (exactly half goes up)
                    Arguments.of(1, "100.00", 1, "100.01", "100.01"),
                    // 300.01/3 = 100.0033… → 100.00 (less than half goes down)
                    Arguments.of(2, "100.00", 1, "100.01", "100.00")
            );
        }
    }

    // ====================================================================
    //  7. Missing price scenario  (domain: the price map has a gap)
    // ====================================================================

    @Nested
    @DisplayName("When a ticker's live price is missing from the price map")
    class MissingPrice {

        @Test
        @DisplayName("should default currentPrice and unrealizedGain to 0.00")
        void missingPriceDefaultsToZero() {
            var portfolio = portfolioWithCash("5000.00");
            portfolio.buy(AAPL, ShareQuantity.of(10), Price.of("100.00"));

            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), AAPL,
                            ShareQuantity.of(10), Price.of("100.00"))
            );
            // Empty price map: it has no price for this ticker
            Map<Ticker, Price> prices = Map.of();

            var result = calculator.getHoldingsPerformance(portfolio, txs, prices);
            var h = result.getFirst();

            assertAll("missing price defaults",
                    () -> assertEquals(bd("0.00"), h.currentPrice(),
                            "currentPrice should be 0.00 when the price map has no price"),
                    () -> assertEquals(bd("0.00"), h.unrealizedGain(),
                            "unrealizedGain should be 0.00 when the price map has no price"),
                    // Non-price fields still calculated normally
                    () -> assertEquals(new BigDecimal("10"), h.quantity()),
                    () -> assertEquals(bd("100.00"), h.averagePurchasePrice()),
                    () -> assertEquals(bd("0.00"), h.realizedGain())
            );
        }
    }

    // ====================================================================
    //  8. Holding not in portfolio  (defensive: data-consistency guard)
    // ====================================================================

    @Nested
    @DisplayName("When the portfolio has no holding for a transacted ticker")
    class HoldingNotInPortfolio {

        @Test
        @DisplayName("should throw HoldingNotFoundException")
        void shouldThrowWhenHoldingMissing() {
            var portfolio = Portfolio.create(ALICE, "Savings");
            // Transaction references AAPL but portfolio has no such holding
            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), AAPL,
                            ShareQuantity.of(5), Price.of("100.00"))
            );
            var prices = Map.of(AAPL, livePrice("110.00"));

            assertThrows(HoldingNotFoundException.class,
                    () -> calculator.getHoldingsPerformance(portfolio, txs, prices));
        }
    }

    // ====================================================================
    //  9. Result immutability  (defensive: enforces unmodifiable contract)
    // ====================================================================

    @Nested
    @DisplayName("Returned list immutability")
    class Immutability {

        @Test
        @DisplayName("returned list should be unmodifiable (List.copyOf)")
        void resultIsImmutable() {
            var portfolio = portfolioWithCash("5000.00");
            portfolio.buy(AAPL, ShareQuantity.of(1), Price.of("50.00"));

            var txs = List.of(
                    Transaction.createPurchase(portfolio.getId(), AAPL,
                            ShareQuantity.of(1), Price.of("50.00"))
            );
            var prices = Map.of(AAPL, livePrice("60.00"));

            var result = calculator.getHoldingsPerformance(portfolio, txs, prices);
            HoldingPerformance extra = new HoldingPerformance("X", BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO);

            assertThrows(UnsupportedOperationException.class,
                    () -> result.add(extra));
        }
    }

    // ====================================================================
    //  10. Large dataset — correctness (not timing)
    //      domain: verifies accumulation over 5 000 transactions
    // ====================================================================

    @Nested
    @DisplayName("Large deterministic dataset")
    class LargeDataset {

        @Test
        @DisplayName("5 000 BUY transactions across 10 tickers — correct totals")
        void fiveThousandTransactions() {
            var portfolio = portfolioWithCash("99999999.00");
            var tickers = IntStream.rangeClosed(1, 10)
                    .mapToObj(i -> Ticker.of("T" + String.valueOf((char) ('A' + i - 1))))
                    .toList();

            var txs = new ArrayList<Transaction>();
            // 500 buys per ticker, each 2 shares @ $50.00
            for (var ticker : tickers) {
                for (int j = 0; j < 500; j++) {
                    portfolio.buy(ticker, ShareQuantity.of(2), Price.of("50.00"));
                    txs.add(Transaction.createPurchase(portfolio.getId(), ticker,
                            ShareQuantity.of(2), Price.of("50.00")));
                }
            }

            var prices = new HashMap<Ticker, Price>();
            for (var ticker : tickers) {
                prices.put(ticker, livePrice("55.00"));
            }

            var result = calculator.getHoldingsPerformance(
                    portfolio, List.copyOf(txs), Map.copyOf(prices));

            assertEquals(10, result.size());

            for (var h : result) {
                assertAll("ticker " + h.ticker(),
                        () -> assertEquals(new BigDecimal("1000"), h.quantity()),   // 500 × 2
                        () -> assertEquals(new BigDecimal("1000"), h.remaining()),
                        () -> assertEquals(bd("50.00"), h.averagePurchasePrice()),
                        () -> assertEquals(bd("55.00"), h.currentPrice()),
                        () -> assertEquals(bd("5000.00"), h.unrealizedGain()),  // (55-50)*1000
                        () -> assertEquals(bd("0.00"), h.realizedGain())
                );
            }
        }
    }
}

