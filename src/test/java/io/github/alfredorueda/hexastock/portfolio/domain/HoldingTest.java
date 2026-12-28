package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Business rules of the {@link Holding} entity, above all the FIFO sale.
 *
 * <p>{@code Holding.create}, {@code buy} and {@code sell} are package-private, because
 * only the {@link Portfolio} aggregate root may call them. This test lives in the same
 * package, so it can call them directly and check the FIFO rule on its own.</p>
 *
 * <p>The order in which lots are <em>loaded from the database</em> is checked in
 * {@code PortfolioRepositoryTest}.</p>
 */
@Tag("fast")
@DisplayName("Holding Domain Tests")
class HoldingTest {

    private static final Ticker GOOGLE = new Ticker("GOOG");
    private static final Price PRICE_100 = Price.of("100.00");
    private static final Price PRICE_120 = Price.of("120.00");
    private static final Price PRICE_90 = Price.of("90.00");
    private static final Price PRICE_110 = Price.of("110.00");
    private static final Price PRICE_150 = Price.of("150.00");

    private Holding holding;

    @BeforeEach
    void setUp() {
        holding = Holding.create(GOOGLE);
    }

    /**
     * Builds a second Java object for the same database row, the way JPA does when it
     * loads a holding: the protected no-arg constructor, then the fields filled in by
     * reflection. Equality must depend on the id only.
     */
    private static Holding loadedCopyOf(Holding original, Ticker ticker) {
        Holding copy = new Holding();
        ReflectionTestUtils.setField(copy, "id", original.getId());
        ReflectionTestUtils.setField(copy, "ticker", ticker);
        return copy;
    }

    @Nested
    @DisplayName("Holding Creation")
    class HoldingCreation {

        @Test
        @DisplayName("Should create a holding with factory method")
        void shouldCreateHoldingWithFactoryMethod() {
            assertNotNull(holding.getId());
            assertEquals(GOOGLE, holding.getTicker());
            assertEquals(ShareQuantity.ZERO, holding.getTotalShares());
            assertTrue(holding.getLots().isEmpty());
        }

        @Test
        @DisplayName("Should give every new holding its own id")
        void shouldGiveEveryHoldingItsOwnId() {
            assertNotEquals(Holding.create(GOOGLE).getId(), Holding.create(GOOGLE).getId());
        }
    }

    @Nested
    @DisplayName("Buying Operations")
    class BuyingOperations {

        @Test
        @DisplayName("Should add a lot when buying shares")
        void shouldAddLotWhenBuyingShares() {
            holding.buy(ShareQuantity.of(10), PRICE_100);

            assertEquals(ShareQuantity.of(10), holding.getTotalShares());
            assertEquals(1, holding.getLots().size());

            Lot lot = holding.getLots().get(0);
            assertEquals(ShareQuantity.of(10), lot.getInitialShares());
            assertEquals(ShareQuantity.of(10), lot.getRemainingShares());
            assertEquals(PRICE_100, lot.getUnitPrice());
            assertNotNull(lot.getPurchasedAt());
        }

        @Test
        @DisplayName("Should add multiple lots when buying multiple times")
        void shouldAddMultipleLotsWhenBuyingMultipleTimes() {
            holding.buy(ShareQuantity.of(10), PRICE_100);
            holding.buy(ShareQuantity.of(5), PRICE_120);

            assertEquals(ShareQuantity.of(15), holding.getTotalShares());
            assertEquals(2, holding.getLots().size());

            Lot firstLot = holding.getLots().get(0);
            assertEquals(ShareQuantity.of(10), firstLot.getRemainingShares());
            assertEquals(PRICE_100, firstLot.getUnitPrice());

            Lot secondLot = holding.getLots().get(1);
            assertEquals(ShareQuantity.of(5), secondLot.getRemainingShares());
            assertEquals(PRICE_120, secondLot.getUnitPrice());
        }

        @Test
        @DisplayName("Should return the lots as a read-only copy")
        void shouldReturnReadOnlyLots() {
            holding.buy(ShareQuantity.of(10), PRICE_100);
            List<Lot> lots = holding.getLots();
            Lot extraLot = Lot.create(ShareQuantity.of(1), PRICE_100, 0);

            assertThrows(UnsupportedOperationException.class, () -> lots.add(extraLot));
            assertEquals(1, holding.getLots().size());
        }
    }

    @Nested
    @DisplayName("Selling Operations")
    class SellingOperations {

        // Traceability: US-07.AC-2 = FIFO ordering acceptance criterion
        @Test
        @DisplayName("Should sell shares from oldest lot first (FIFO)")
        @SpecificationRef(value = "US-07.AC-2", level = TestLevel.DOMAIN)
        void shouldSellSharesFromOldestLotFirst() {
            holding.buy(ShareQuantity.of(10), PRICE_100);
            holding.buy(ShareQuantity.of(5), PRICE_120);

            SellResult result = holding.sell(ShareQuantity.of(8), PRICE_110);

            assertEquals(ShareQuantity.of(7), holding.getTotalShares());
            assertEquals(ShareQuantity.of(2), holding.getLots().get(0).getRemainingShares());
            assertEquals(ShareQuantity.of(5), holding.getLots().get(1).getRemainingShares());

            assertEquals(Money.of("880.00"), result.proceeds());
            assertEquals(Money.of("800.00"), result.costBasis());
            assertEquals(Money.of("80.00"), result.profit());
        }

        @Test
        @DisplayName("Should sell shares across multiple lots if needed")
        @SpecificationRef(value = "US-07.FIFO-2", level = TestLevel.DOMAIN, feature = "sell-stocks.feature")
        void shouldSellSharesAcrossMultipleLots() {
            holding.buy(ShareQuantity.of(10), PRICE_100);
            holding.buy(ShareQuantity.of(5), PRICE_120);

            SellResult result = holding.sell(ShareQuantity.of(12), PRICE_110);

            assertEquals(ShareQuantity.of(3), holding.getTotalShares());
            assertEquals(1, holding.getLots().size());

            Lot remainingLot = holding.getLots().getFirst();
            assertEquals(ShareQuantity.of(3), remainingLot.getRemainingShares());
            assertEquals(PRICE_120, remainingLot.getUnitPrice());

            assertEquals(Money.of("1320.00"), result.proceeds());
            assertEquals(Money.of("1240.00"), result.costBasis());
            assertEquals(Money.of("80.00"), result.profit());
        }

        @Test
        @DisplayName("Should throw exception when selling more shares than available")
        @SpecificationRef(value = "US-07.AC-3", level = TestLevel.DOMAIN)
        void shouldThrowExceptionWhenSellingMoreSharesThanAvailable() {
            holding.buy(ShareQuantity.of(10), PRICE_100);
            ShareQuantity excessive = ShareQuantity.of(15);

            ConflictQuantityException exception =
                    assertThrows(ConflictQuantityException.class, () -> holding.sell(excessive, PRICE_110));

            assertEquals("Not enough shares to sell. Available: 10, Requested: 15", exception.getMessage());
            assertEquals(ShareQuantity.of(10), holding.getTotalShares());
        }

        @Test
        @DisplayName("Should handle selling at a loss")
        @SpecificationRef(value = "US-07.AC-1", level = TestLevel.DOMAIN)
        void shouldHandleSellingAtALoss() {
            holding.buy(ShareQuantity.of(10), PRICE_100);

            SellResult result = holding.sell(ShareQuantity.of(5), PRICE_90);

            assertEquals(ShareQuantity.of(5), holding.getTotalShares());
            assertEquals(Money.of("450.00"), result.proceeds());
            assertEquals(Money.of("500.00"), result.costBasis());
            assertEquals(Money.of("-50.00"), result.profit());
        }

        @Test
        @DisplayName("Should correctly sell shares across multiple lots with FIFO")
        @SpecificationRef(value = "US-07.FIFO-2", level = TestLevel.DOMAIN, feature = "sell-stocks.feature")
        void testSellStockWithMultipleLots() {
            holding.buy(ShareQuantity.of(10), Price.of("100.00"));
            holding.buy(ShareQuantity.of(15), Price.of("105.00"));
            holding.buy(ShareQuantity.of(20), Price.of("110.00"));
            holding.buy(ShareQuantity.of(25), Price.of("115.00"));
            holding.buy(ShareQuantity.of(30), Price.of("120.00"));

            ShareQuantity sharesToSell = ShareQuantity.of(50);
            Price sellPrice = Price.of("130.00");
            SellResult result = holding.sell(sharesToSell, sellPrice);

            assertEquals(2, holding.getLots().size());
            Lot lot4 = holding.getLots().get(0);
            Lot lot5 = holding.getLots().get(1);
            assertEquals(ShareQuantity.of(20), lot4.getRemainingShares());
            assertEquals(Price.of("115.00"), lot4.getUnitPrice());
            assertEquals(ShareQuantity.of(30), lot5.getRemainingShares());
            assertEquals(Price.of("120.00"), lot5.getUnitPrice());
            assertEquals(Money.of("1150.00"), result.profit());
        }

        // Traceability: US-07.FIFO-2 = Gherkin scenario "Selling shares consumed
        // across multiple lots" in sell-stocks.feature
        @Test
        @DisplayName("Should sell shares across multiple lots using FIFO (Gherkin scenario)")
        @SpecificationRef(value = "US-07.FIFO-2", level = TestLevel.DOMAIN, feature = "sell-stocks.feature")
        void shouldSellSharesAcrossMultipleLots_GherkinScenario() {
            // Background: buy 10 shares @ 100, then 5 shares @ 120
            holding.buy(ShareQuantity.of(10), PRICE_100);
            holding.buy(ShareQuantity.of(5), PRICE_120);

            // When: sell 12 shares @ 150 (market price from Gherkin)
            SellResult result = holding.sell(ShareQuantity.of(12), PRICE_150);

            // Then: 3 remaining shares, only Lot #2 survives
            assertEquals(ShareQuantity.of(3), holding.getTotalShares());
            assertEquals(1, holding.getLots().size());

            Lot remainingLot = holding.getLots().getFirst();
            assertEquals(ShareQuantity.of(3), remainingLot.getRemainingShares());
            assertEquals(PRICE_120, remainingLot.getUnitPrice());

            // And: financial results match Gherkin expectations
            assertEquals(Money.of("1800.00"), result.proceeds());
            assertEquals(Money.of("1240.00"), result.costBasis());
            assertEquals(Money.of("560.00"), result.profit());
        }

        @Test
        @DisplayName("Should remove every lot when all shares are sold")
        void shouldRemoveEveryLotWhenAllSharesAreSold() {
            holding.buy(ShareQuantity.of(10), PRICE_100);
            holding.buy(ShareQuantity.of(5), PRICE_120);

            SellResult result = holding.sell(ShareQuantity.of(15), PRICE_110);

            assertEquals(ShareQuantity.ZERO, holding.getTotalShares());
            assertTrue(holding.getLots().isEmpty());
            assertEquals(Money.of("1600.00"), result.costBasis());
        }
    }

    @Nested
    @DisplayName("Valuation")
    class Valuation {

        @Test
        @DisplayName("Should value the remaining shares at purchase price and at a current price")
        void shouldValueRemainingShares() {
            holding.buy(ShareQuantity.of(10), PRICE_100);
            holding.buy(ShareQuantity.of(5), PRICE_120);
            holding.sell(ShareQuantity.of(8), PRICE_110);   // 2 @ 100 and 5 @ 120 remain

            assertEquals(Money.of("800.00"), holding.getRemainingSharesPurchasePrice());
            assertEquals(Money.of("1050.00"), holding.getTheoreticSalePrice(PRICE_150));
            assertEquals(Money.of("250.00"), holding.getUnrealizedGain(PRICE_150));
        }
    }

    @Nested
    @DisplayName("Holding Equality and HashCode")
    class HoldingEquality {

        @Test
        @DisplayName("Should be equal when IDs are the same")
        void shouldBeEqualWhenIdsAreSame() {
            Holding holding1 = Holding.create(GOOGLE);
            Holding holding2 = loadedCopyOf(holding1, new Ticker("AAPL"));
            holding1.buy(ShareQuantity.of(10), PRICE_100);
            holding2.buy(ShareQuantity.of(20), PRICE_120);

            assertEquals(holding1, holding2);
            assertEquals(holding2, holding1);
        }

        @Test
        @DisplayName("Should not be equal when IDs are different")
        void shouldNotBeEqualWhenIdsAreDifferent() {
            Holding holding1 = Holding.create(GOOGLE);
            Holding holding2 = Holding.create(GOOGLE);

            assertNotEquals(holding1, holding2);
            assertNotEquals(holding2, holding1);
        }

        @Test
        @DisplayName("Should be equal to itself (reflexive)")
        void shouldBeEqualToItself() {
            assertEquals(holding, holding);
        }

        @Test
        @DisplayName("Should not be equal to null")
        void shouldNotBeEqualToNull() {
            assertNotEquals(null, holding);
        }

        @Test
        @DisplayName("Should not be equal to different type")
        void shouldNotBeEqualToDifferentType() {
            String notAHolding = "not a holding";
            assertNotEquals(holding, notAHolding);
        }

        @Test
        @DisplayName("Should have same hashCode when equal")
        void shouldHaveSameHashCodeWhenEqual() {
            Holding holding1 = Holding.create(GOOGLE);
            Holding holding2 = loadedCopyOf(holding1, new Ticker("AAPL"));
            holding1.buy(ShareQuantity.of(10), PRICE_100);
            holding2.buy(ShareQuantity.of(20), PRICE_120);

            assertEquals(holding1.hashCode(), holding2.hashCode());
        }

        @Test
        @DisplayName("Should maintain equality after state changes")
        void shouldMaintainEqualityAfterStateChanges() {
            Holding holding1 = Holding.create(GOOGLE);
            Holding holding2 = loadedCopyOf(holding1, GOOGLE);

            holding1.buy(ShareQuantity.of(10), PRICE_100);
            holding1.sell(ShareQuantity.of(5), PRICE_110);

            assertEquals(holding1, holding2);
            assertEquals(holding1.hashCode(), holding2.hashCode());
        }

        @Test
        @DisplayName("Should work correctly in HashSet")
        void shouldWorkCorrectlyInHashSet() {
            Holding holding1 = Holding.create(GOOGLE);
            Holding holding2 = loadedCopyOf(holding1, new Ticker("AAPL"));
            Set<Holding> holdingSet = new HashSet<>();

            holdingSet.add(holding1);
            holdingSet.add(holding2);

            assertEquals(1, holdingSet.size());
            assertTrue(holdingSet.contains(holding1));
            assertTrue(holdingSet.contains(holding2));
        }

        @Test
        @DisplayName("Should work correctly in HashMap")
        void shouldWorkCorrectlyInHashMap() {
            Holding holding1 = Holding.create(GOOGLE);
            Holding holding2 = loadedCopyOf(holding1, new Ticker("AAPL"));
            Map<Holding, String> holdingMap = new HashMap<>();

            holdingMap.put(holding1, "First");
            holdingMap.put(holding2, "Second");

            assertEquals(1, holdingMap.size());
            assertEquals("Second", holdingMap.get(holding1));
            assertEquals("Second", holdingMap.get(holding2));
        }
    }
}
