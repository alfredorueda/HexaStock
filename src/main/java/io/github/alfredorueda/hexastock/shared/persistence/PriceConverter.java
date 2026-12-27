package io.github.alfredorueda.hexastock.shared.persistence;

import io.github.alfredorueda.hexastock.shared.domain.Price;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.math.BigDecimal;

/**
 * Stores a {@link Price} field as one {@code DECIMAL} column.
 *
 * <p>Applied automatically to every {@code Price} field of every entity. See
 * {@link MoneyConverter} for why the shared value objects use converters.</p>
 */
@Converter(autoApply = true)
public class PriceConverter implements AttributeConverter<Price, BigDecimal> {

    @Override
    public BigDecimal convertToDatabaseColumn(Price price) {
        return price == null ? null : price.value();
    }

    @Override
    public Price convertToEntityAttribute(BigDecimal value) {
        return value == null ? null : Price.of(value);
    }
}
