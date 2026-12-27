package io.github.alfredorueda.hexastock.shared.persistence;

import io.github.alfredorueda.hexastock.shared.domain.Money;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.math.BigDecimal;

/**
 * Stores a {@link Money} field as one {@code DECIMAL} column.
 *
 * <p><strong>Why a converter and not {@code @Embeddable}?</strong> Each shared value
 * object wraps a single value, so one column is enough. With {@code autoApply = true}
 * an entity simply declares {@code private Money balance;} and the column is called
 * {@code balance}. An {@code @Embeddable} record would name its column after the record
 * component ({@code amount}), so every entity with two {@code Money} fields would need
 * {@code @AttributeOverride} annotations to tell the columns apart.</p>
 *
 * <p>The value object stays exactly as it is: immutable and validated. Reading a row
 * goes through {@link Money#of(BigDecimal)}, so the database cannot create an invalid
 * {@code Money}.</p>
 */
@Converter(autoApply = true)
public class MoneyConverter implements AttributeConverter<Money, BigDecimal> {

    @Override
    public BigDecimal convertToDatabaseColumn(Money money) {
        return money == null ? null : money.amount();
    }

    @Override
    public Money convertToEntityAttribute(BigDecimal amount) {
        return amount == null ? null : Money.of(amount);
    }
}
