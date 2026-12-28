package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

/**
 * One purchase of shares: how many were bought, at what price and when, and how many
 * are still owned.
 *
 * <p>Lot belongs to the Portfolio aggregate, inside a {@link Holding}. Only the holding
 * reduces it, during a FIFO sale.</p>
 */
@Entity
@Table(name = "lot")
public class Lot {

    @Id
    private String id;

    private ShareQuantity initialShares;

    private ShareQuantity remainingShares;

    private Price unitPrice;

    /** The holding assigns an ordinal to break ties in the stored purchase time. */
    private long purchaseOrder;
    private LocalDateTime purchasedAt;

    protected Lot() {
        // for JPA
    }

    private Lot(String id, ShareQuantity initialShares, ShareQuantity remainingShares,
                Price unitPrice, LocalDateTime purchasedAt, long purchaseOrder) {
        this.purchaseOrder = purchaseOrder;
        this.id = Objects.requireNonNull(id, "Lot id must not be null");
        this.initialShares = Objects.requireNonNull(initialShares, "Initial shares must not be null");
        this.remainingShares = Objects.requireNonNull(remainingShares, "Remaining shares must not be null");
        this.unitPrice = Objects.requireNonNull(unitPrice, "Unit price must not be null");
        this.purchasedAt = Objects.requireNonNull(purchasedAt, "Purchase date must not be null");
    }

    /**
     * Creates the lot of a new purchase, bought now.
     *
     * @param purchaseOrder the next purchase ordinal within the holding
     * @param quantity the number of shares bought
     * @param unitPrice the price paid per share
     * @throws InvalidQuantityException if the quantity is not positive
     */
    static Lot create(ShareQuantity quantity, Price unitPrice, long purchaseOrder) {
        if (!quantity.isPositive()) {
            throw new InvalidQuantityException("Quantity must be positive");
        }
        return new Lot(UUID.randomUUID().toString(), quantity, quantity, unitPrice, LocalDateTime.now(), purchaseOrder);
    }

    /**
     * Takes shares out of this lot because they were sold.
     *
     * @param quantity the number of shares sold from this lot
     * @throws ConflictQuantityException if the lot has fewer shares than that
     */
    void reduce(ShareQuantity quantity) {
        if (quantity.value() > remainingShares.value()) {
            throw new ConflictQuantityException("Cannot reduce by more than remaining quantity");
        }
        remainingShares = remainingShares.subtract(quantity);
    }

    /**
     * What {@code quantity} shares of this lot cost when they were bought.
     */
    public Money calculateCostBasis(ShareQuantity quantity) {
        return unitPrice.multiply(quantity);
    }

    public String getId() {
        return id;
    }

    public ShareQuantity getInitialShares() {
        return initialShares;
    }

    public ShareQuantity getRemainingShares() {
        return remainingShares;
    }

    public Price getUnitPrice() {
        return unitPrice;
    }

    public LocalDateTime getPurchasedAt() {
        return purchasedAt;
    }

    public boolean isEmpty() {
        return remainingShares.isZero();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Lot lot)) return false;
        return Objects.equals(id, lot.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
