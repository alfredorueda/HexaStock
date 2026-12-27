package io.github.alfredorueda.hexastock.shared.persistence;

import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Stores a {@link Ticker} field as one {@code VARCHAR} column.
 *
 * <p>Applied automatically to every {@code Ticker} field of every entity. See
 * {@link MoneyConverter} for why the shared value objects use converters.</p>
 */
@Converter(autoApply = true)
public class TickerConverter implements AttributeConverter<Ticker, String> {

    @Override
    public String convertToDatabaseColumn(Ticker ticker) {
        return ticker == null ? null : ticker.value();
    }

    @Override
    public Ticker convertToEntityAttribute(String value) {
        return value == null ? null : Ticker.of(value);
    }
}
