package io.github.alfredorueda.hexastock.shared.persistence;

import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Stores a {@link ShareQuantity} field as one {@code INTEGER} column.
 *
 * <p>Applied automatically to every {@code ShareQuantity} field of every entity. See
 * {@link MoneyConverter} for why the shared value objects use converters.</p>
 */
@Converter(autoApply = true)
public class ShareQuantityConverter implements AttributeConverter<ShareQuantity, Integer> {

    @Override
    public Integer convertToDatabaseColumn(ShareQuantity quantity) {
        return quantity == null ? null : quantity.value();
    }

    @Override
    public ShareQuantity convertToEntityAttribute(Integer value) {
        return value == null ? null : ShareQuantity.of(value);
    }
}
