package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Lot represents a specific purchase of shares for a particular stock.
 *
 * <p>In DDD terms, this is an <strong>Entity</strong> inside the Portfolio aggregate,
 * held by a {@link Holding}.
 * It tracks the details of a single stock purchase transaction.</p>
 */
public class Lot {
    private LotId id;
    private ShareQuantity initialShares;
    private ShareQuantity remainingShares;
    private Price unitPrice;
    private LocalDateTime purchasedAt;

    /**
     * Constructs a Lot with the specified attributes.
     *
     * @param id The unique identifier for the lot
     * @param initialShares The number of shares initially purchased
     * @param remainingShares The number of shares currently remaining
     * @param unitPrice The price paid per share
     * @param purchasedAt The date and time of purchase
     */
    public Lot(LotId id, ShareQuantity initialShares, ShareQuantity remainingShares, Price unitPrice, LocalDateTime purchasedAt) {
        Objects.requireNonNull(id, "Lot id must not be null");
        Objects.requireNonNull(initialShares, "Initial shares must not be null");
        Objects.requireNonNull(remainingShares, "Remaining shares must not be null");
        Objects.requireNonNull(unitPrice, "Unit price must not be null");
        Objects.requireNonNull(purchasedAt, "Purchase date must not be null");

        this.id = id;
        this.initialShares = initialShares;
        this.remainingShares = remainingShares;
        this.unitPrice = unitPrice;
        this.purchasedAt = purchasedAt;
    }

    /**
     * Factory method to create a new Lot for a purchase.
     * Package-private: only {@link Holding} creates lots, when shares are bought.
     *
     * @param quantity The number of shares purchased
     * @param unitPrice The price paid per share
     * @return A new Lot instance
     */
    static Lot create(ShareQuantity quantity, Price unitPrice) {
        if (!quantity.isPositive()) {
            throw new InvalidQuantityException("Quantity must be positive");
        }
        return new Lot(LotId.generate(), quantity, quantity, unitPrice, LocalDateTime.now());
    }

    /**
     * Reduces the number of remaining shares in this lot.
     * Package-private: only {@link Holding} calls it, during a FIFO sale.
     *
     * @param quantity The number of shares to reduce
     * @throws ConflictQuantityException if attempting to reduce by more shares than remain
     */
    void reduce(ShareQuantity quantity) {
        if (quantity.value() > remainingShares.value()) {
            throw new ConflictQuantityException("Cannot reduce by more than remaining quantity");
        }
        remainingShares = remainingShares.subtract(quantity);
    }

    /**
     * Calculates the cost basis for a given quantity of shares from this lot.
     *
     * @param quantity The number of shares
     * @return The cost basis as Money
     */
    public Money calculateCostBasis(ShareQuantity quantity) {
        return unitPrice.multiply(quantity);
    }

    public LotId getId() {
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
