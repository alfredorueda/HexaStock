package io.github.alfredorueda.hexastock.shared.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("fast")
@DisplayName("ShareQuantity Value Object Tests")
class ShareQuantityTest {

    @Test
    @DisplayName("Zero shares is a valid state, a negative number is not")
    void neverNegative() {
        assertEquals(0, ShareQuantity.of(0).value());
        assertThrows(InvalidQuantityException.class, () -> ShareQuantity.of(-1));
    }

    @Test
    @DisplayName("An order needs at least one share")
    void positiveRejectsZero() {
        assertEquals(1, ShareQuantity.positive(1).value());
        assertThrows(InvalidQuantityException.class, () -> ShareQuantity.positive(0));
        assertThrows(InvalidQuantityException.class, () -> ShareQuantity.positive(-1));
    }

    @Test
    @DisplayName("Subtracting more shares than there are is rejected")
    void subtractNeverGoesBelowZero() {
        assertEquals(ShareQuantity.ZERO, ShareQuantity.of(5).subtract(ShareQuantity.of(5)));
        ShareQuantity five = ShareQuantity.of(5);
        ShareQuantity six = ShareQuantity.of(6);
        assertThrows(InvalidQuantityException.class, () -> five.subtract(six));
    }
}
