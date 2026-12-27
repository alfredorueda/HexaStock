package io.github.alfredorueda.hexastock.shared.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the Price value object: what it rounds and what it rejects.
 */
@Tag("fast")
@DisplayName("Price Value Object Tests")
class PriceTest {

    @Test
    @DisplayName("Should round to cents, with half a cent going up")
    void shouldRoundToCents() {
        assertEquals(new BigDecimal("10.13"), Price.of("10.125").value());
        assertEquals(new BigDecimal("0.01"), Price.of("0.005").value());
    }

    @Test
    @DisplayName("Should reject a price that is not positive after rounding")
    void shouldRejectAPriceThatIsNotPositive() {
        for (String value : new String[] {"-1.00", "0", "0.004"}) {
            assertThrows(InvalidAmountException.class, () -> Price.of(value));
        }
    }
}
