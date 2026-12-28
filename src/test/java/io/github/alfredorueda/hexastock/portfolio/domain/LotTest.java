package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Business rules of the {@link Lot} entity: one purchase of shares.
 *
 * <p>{@code Lot.create} and {@code reduce} are package-private: only a {@link Holding}
 * creates and reduces lots. This test lives in the same package, so it can call them.</p>
 */
@Tag("fast")
@DisplayName("Lot Domain Tests")
class LotTest {

    private static final Price VALID_PRICE = Price.of("100.00");
    private static final LocalDateTime NOW = LocalDateTime.now();

    /**
     * Builds a second Java object for the same database row, the way JPA does when it
     * loads a lot: the protected no-arg constructor, then the fields filled in by
     * reflection. Equality must depend on the id only.
     */
    private static Lot loadedCopyOf(Lot original, int initialShares, int remainingShares,
                                    Price unitPrice, LocalDateTime purchasedAt) {
        Lot copy = new Lot();
        ReflectionTestUtils.setField(copy, "id", original.getId());
        ReflectionTestUtils.setField(copy, "initialShares", ShareQuantity.of(initialShares));
        ReflectionTestUtils.setField(copy, "remainingShares", ShareQuantity.of(remainingShares));
        ReflectionTestUtils.setField(copy, "unitPrice", unitPrice);
        ReflectionTestUtils.setField(copy, "purchasedAt", purchasedAt);
        return copy;
    }

    @Nested
    @DisplayName("Lot Creation")
    class LotCreation {

        @Test
        @DisplayName("Should create lot with factory method")
        void shouldCreateLotWithFactoryMethod() {
            ShareQuantity quantity = ShareQuantity.of(10);

            Lot lot = Lot.create(quantity, VALID_PRICE, 0);

            assertNotNull(lot.getId());
            assertEquals(quantity, lot.getInitialShares());
            assertEquals(quantity, lot.getRemainingShares());
            assertEquals(VALID_PRICE, lot.getUnitPrice());
            assertNotNull(lot.getPurchasedAt());
            assertFalse(lot.isEmpty());
        }

        @Test
        @DisplayName("Should record the purchase time when the lot is created")
        void shouldRecordPurchaseTime() {
            LocalDateTime before = LocalDateTime.now();

            Lot lot = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);

            assertFalse(lot.getPurchasedAt().isBefore(before));
            assertFalse(lot.getPurchasedAt().isAfter(LocalDateTime.now()));
        }

        @Test
        @DisplayName("Should throw exception when creating with zero quantity")
        void shouldThrowExceptionWhenCreatingWithZeroQuantity() {
            assertThrows(InvalidQuantityException.class,
                    () -> Lot.create(ShareQuantity.ZERO, VALID_PRICE, 0));
        }
    }

    @Nested
    @DisplayName("Lot Operations")
    class LotOperations {

        @Test
        @DisplayName("Should reduce remaining quantity")
        void shouldReduceRemainingQuantity() {
            Lot lot = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);

            lot.reduce(ShareQuantity.of(3));

            assertEquals(ShareQuantity.of(10), lot.getInitialShares());
            assertEquals(ShareQuantity.of(7), lot.getRemainingShares());
        }

        @Test
        @DisplayName("Should reduce to zero")
        void shouldReduceToZero() {
            Lot lot = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);

            lot.reduce(ShareQuantity.of(10));

            assertEquals(ShareQuantity.of(10), lot.getInitialShares());
            assertEquals(ShareQuantity.ZERO, lot.getRemainingShares());
            assertTrue(lot.isEmpty());
        }

        @Test
        @DisplayName("Should throw exception when reducing by more than remaining")
        void shouldThrowExceptionWhenReducingByMoreThanRemaining() {
            Lot lot = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            ShareQuantity excessive = ShareQuantity.of(15);

            assertThrows(ConflictQuantityException.class, () -> lot.reduce(excessive));
        }

        @Test
        @DisplayName("Should throw exception when reducing already depleted lot")
        void shouldThrowExceptionWhenReducingDepletedLot() {
            Lot lot = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            lot.reduce(ShareQuantity.of(10));
            ShareQuantity one = ShareQuantity.of(1);

            assertThrows(ConflictQuantityException.class, () -> lot.reduce(one));
        }

        @Test
        @DisplayName("Should handle multiple reductions")
        void shouldHandleMultipleReductions() {
            Lot lot = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);

            lot.reduce(ShareQuantity.of(3));
            lot.reduce(ShareQuantity.of(2));
            lot.reduce(ShareQuantity.of(4));

            assertEquals(ShareQuantity.of(10), lot.getInitialShares());
            assertEquals(ShareQuantity.of(1), lot.getRemainingShares());
        }

        @Test
        @DisplayName("Should calculate cost basis correctly")
        void shouldCalculateCostBasisCorrectly() {
            Lot lot = Lot.create(ShareQuantity.of(10), Price.of("50.00"), 0);

            Money costBasis = lot.calculateCostBasis(ShareQuantity.of(5));

            assertEquals(Money.of("250.00"), costBasis);
        }
    }

    @Nested
    @DisplayName("Lot Equality and HashCode")
    class LotEquality {

        @Test
        @DisplayName("Should be equal when IDs are the same")
        void shouldBeEqualWhenIdsAreSame() {
            Lot lot1 = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            Lot lot2 = loadedCopyOf(lot1, 20, 15, Price.of("200.00"), NOW.plusDays(1));

            assertEquals(lot1, lot2);
            assertEquals(lot2, lot1);
        }

        @Test
        @DisplayName("Should not be equal when IDs are different")
        void shouldNotBeEqualWhenIdsAreDifferent() {
            Lot lot1 = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            Lot lot2 = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);

            assertNotEquals(lot1, lot2);
            assertNotEquals(lot2, lot1);
        }

        @Test
        @DisplayName("Should be equal to itself (reflexive)")
        void shouldBeEqualToItself() {
            Lot lot = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            assertEquals(lot, lot);
        }

        @Test
        @DisplayName("Should not be equal to null")
        void shouldNotBeEqualToNull() {
            Lot lot = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            assertNotEquals(null, lot);
        }

        @Test
        @DisplayName("Should not be equal to different type")
        void shouldNotBeEqualToDifferentType() {
            Lot lot = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            String notALot = "not a lot";
            assertNotEquals(lot, notALot);
        }

        @Test
        @DisplayName("Should have same hashCode when equal")
        void shouldHaveSameHashCodeWhenEqual() {
            Lot lot1 = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            Lot lot2 = loadedCopyOf(lot1, 20, 15, Price.of("200.00"), NOW.plusDays(1));

            assertEquals(lot1.hashCode(), lot2.hashCode());
        }

        @Test
        @DisplayName("Should maintain equality after state changes")
        void shouldMaintainEqualityAfterStateChanges() {
            Lot lot1 = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            Lot lot2 = loadedCopyOf(lot1, 10, 10, VALID_PRICE, lot1.getPurchasedAt());

            lot1.reduce(ShareQuantity.of(5));

            assertEquals(lot1, lot2);
            assertEquals(lot1.hashCode(), lot2.hashCode());
        }

        @Test
        @DisplayName("Should work correctly in HashSet")
        void shouldWorkCorrectlyInHashSet() {
            Lot lot1 = Lot.create(ShareQuantity.of(10), VALID_PRICE, 0);
            Lot lot2 = loadedCopyOf(lot1, 20, 15, Price.of("200.00"), NOW.plusDays(1));
            Set<Lot> lotSet = new HashSet<>();

            lotSet.add(lot1);
            lotSet.add(lot2);

            assertEquals(1, lotSet.size());
            assertTrue(lotSet.contains(lot1));
            assertTrue(lotSet.contains(lot2));
        }
    }
}
