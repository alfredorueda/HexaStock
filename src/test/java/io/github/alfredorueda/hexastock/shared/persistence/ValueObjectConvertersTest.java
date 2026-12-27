package io.github.alfredorueda.hexastock.shared.persistence;

import io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException;
import io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException;
import io.github.alfredorueda.hexastock.shared.domain.InvalidTickerException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for the JPA converters of the shared value objects.
 *
 * <p>Each converter turns one value object into one column and back. Hibernate calls
 * them when it writes and reads an entity; here the test calls them directly, so no
 * database is needed. Reading a column goes through the value object's own checks,
 * so a bad value in the database cannot become an invalid object.</p>
 */
@Tag("fast")
@DisplayName("JPA converters of the shared value objects")
class ValueObjectConvertersTest {

    @Nested
    @DisplayName("MoneyConverter")
    class MoneyConverterTests {

        private final MoneyConverter converter = new MoneyConverter();

        @Test
        @DisplayName("stores Money as its amount and reads it back with scale 2")
        void roundTrip() {
            BigDecimal column = converter.convertToDatabaseColumn(Money.of("1000.50"));

            assertThat(column).isEqualTo(new BigDecimal("1000.50"));
            assertThat(converter.convertToEntityAttribute(new BigDecimal("12.5"))).isEqualTo(Money.of("12.50"));
        }

        @Test
        @DisplayName("keeps null as null")
        void keepsNull() {
            assertThat(converter.convertToDatabaseColumn(null)).isNull();
            assertThat(converter.convertToEntityAttribute(null)).isNull();
        }
    }

    @Nested
    @DisplayName("PriceConverter")
    class PriceConverterTests {

        private final PriceConverter converter = new PriceConverter();

        @Test
        @DisplayName("stores Price as its value and reads it back")
        void roundTrip() {
            assertThat(converter.convertToDatabaseColumn(Price.of("150.25"))).isEqualTo(new BigDecimal("150.25"));
            assertThat(converter.convertToEntityAttribute(new BigDecimal("150.25"))).isEqualTo(Price.of("150.25"));
        }

        @Test
        @DisplayName("keeps null as null (deposits and withdrawals have no unit price)")
        void keepsNull() {
            assertThat(converter.convertToDatabaseColumn(null)).isNull();
            assertThat(converter.convertToEntityAttribute(null)).isNull();
        }

        @Test
        @DisplayName("rejects a non-positive price read from the database")
        void rejectsInvalidColumnValue() {
            BigDecimal zero = BigDecimal.ZERO;

            assertThatThrownBy(() -> converter.convertToEntityAttribute(zero))
                    .isInstanceOf(InvalidAmountException.class);
        }
    }

    @Nested
    @DisplayName("ShareQuantityConverter")
    class ShareQuantityConverterTests {

        private final ShareQuantityConverter converter = new ShareQuantityConverter();

        @Test
        @DisplayName("stores ShareQuantity as an integer and reads it back, zero included")
        void roundTrip() {
            assertThat(converter.convertToDatabaseColumn(ShareQuantity.of(15))).isEqualTo(15);
            assertThat(converter.convertToEntityAttribute(15)).isEqualTo(ShareQuantity.of(15));
            assertThat(converter.convertToEntityAttribute(0)).isEqualTo(ShareQuantity.ZERO);
        }

        @Test
        @DisplayName("rejects a negative quantity read from the database")
        void rejectsInvalidColumnValue() {
            assertThatThrownBy(() -> converter.convertToEntityAttribute(-1))
                    .isInstanceOf(InvalidQuantityException.class);
        }
    }

    @Nested
    @DisplayName("TickerConverter")
    class TickerConverterTests {

        private final TickerConverter converter = new TickerConverter();

        @Test
        @DisplayName("stores Ticker as its symbol and reads it back")
        void roundTrip() {
            assertThat(converter.convertToDatabaseColumn(Ticker.of("AAPL"))).isEqualTo("AAPL");
            assertThat(converter.convertToEntityAttribute("AAPL")).isEqualTo(Ticker.of("AAPL"));
        }

        @Test
        @DisplayName("keeps null as null (deposits and withdrawals have no ticker)")
        void keepsNull() {
            assertThat(converter.convertToDatabaseColumn(null)).isNull();
            assertThat(converter.convertToEntityAttribute(null)).isNull();
        }

        @Test
        @DisplayName("rejects an invalid symbol read from the database")
        void rejectsInvalidColumnValue() {
            assertThatThrownBy(() -> converter.convertToEntityAttribute("aapl"))
                    .isInstanceOf(InvalidTickerException.class);
        }
    }
}
