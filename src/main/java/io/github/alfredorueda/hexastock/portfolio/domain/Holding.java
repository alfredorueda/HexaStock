package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

import java.util.*;

/**
 * Holding represents the ownership of a specific stock within a portfolio.
 *
 * <p>In DDD terms, this is an <strong>Entity</strong> that belongs to the Portfolio aggregate.
 * It tracks all lots (purchases) of a particular stock and handles the selling
 * process using the FIFO (First-In-First-Out) accounting method.</p>
 */
public class Holding {
    private HoldingId id;
    private Ticker ticker;
    private final List<Lot> lots = new ArrayList<>();

    public Holding(HoldingId id, Ticker ticker) {
        Objects.requireNonNull(id, "Holding id must not be null");
        Objects.requireNonNull(ticker, "Ticker must not be null");
        this.id = id;
        this.ticker = ticker;
    }

    /**
     * Opens a new, empty holding. Package-private: only {@link Portfolio} opens holdings.
     */
    static Holding create(Ticker ticker) {
        return new Holding(HoldingId.generate(), ticker);
    }

    /**
     * Buys shares of this stock, creating a new Lot to track the purchase.
     * Package-private: only {@link Portfolio}, the aggregate root, calls it.
     *
     * @param quantity The number of shares to buy
     * @param unitPrice The price per share
     * @throws io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException if the holding would have too many shares to count
     */
    void buy(ShareQuantity quantity, Price unitPrice) {
        getTotalShares().add(quantity); // throws if the total would be too large
        Lot lot = Lot.create(quantity, unitPrice);
        lots.add(lot);
    }

    /**
     * Sells shares of this stock using the FIFO (First-In-First-Out) accounting method.
     * Package-private: only {@link Portfolio}, the aggregate root, calls it.
     *
     * @param quantity The number of shares to sell
     * @param sellPrice The current market price per share
     * @return A SellResult containing proceeds, cost basis, and profit information
     * @throws ConflictQuantityException if there are not enough shares to sell
     */
    SellResult sell(ShareQuantity quantity, Price sellPrice) {
        if (getTotalShares().isLessThan(quantity)) {
            throw new ConflictQuantityException(
                    "Not enough shares to sell. Available: " + getTotalShares().value()
                            + ", Requested: " + quantity.value());
        }

        Money proceeds = sellPrice.multiply(quantity);
        Money costBasis = Money.ZERO;
        List<ShareQuantity> takes = new ArrayList<>();
        ShareQuantity remaining = quantity;
        for (Lot lot : lots) {
            if (remaining.isZero()) {
                break;
            }
            ShareQuantity take = lot.getRemainingShares().min(remaining);
            costBasis = costBasis.add(lot.calculateCostBasis(take));
            takes.add(take);
            remaining = remaining.subtract(take);
        }

        // Finish all monetary calculations before changing the first lot.
        SellResult result = SellResult.of(proceeds, costBasis);
        Iterator<Lot> iterator = lots.iterator();
        for (ShareQuantity take : takes) {
            Lot lot = iterator.next();
            lot.reduce(take);
            if (lot.isEmpty()) {
                iterator.remove();
            }
        }
        return result;
    }

    public ShareQuantity getTotalShares() {
        return lots.stream()
                .map(Lot::getRemainingShares)
                .reduce(ShareQuantity.ZERO, ShareQuantity::add);
    }

    public HoldingId getId() {
        return id;
    }

    public Ticker getTicker() {
        return ticker;
    }

    public List<Lot> getLots() {
        return List.copyOf(lots);
    }

    /**
     * Persistence-only hook used to reconstitute the aggregate from storage.
     *
     * <p>Inserts the lot in chronological (FIFO) order by {@code purchasedAt},
     * preserving the adapter's purchase order for equal timestamps. JPA stores
     * the relative position, while MongoDB keeps the array order.</p>
     *
     * <p>Not a business operation: the lot arrives without any cash leaving the portfolio.
     * Only the persistence adapters may call it (ArchUnit rule 13).</p>
     */
    public void addLotFromPersistence(Lot lot) {
        boolean exists = lots.stream().anyMatch(l -> l.getId().equals(lot.getId()));
        if (exists) {
            throw new EntityExistsException("Lot " + lot.getId() + " already exists");
        }
        // Insert in FIFO order by purchasedAt to guarantee correct sell ordering
        int insertPos = lots.size();
        for (int i = 0; i < lots.size(); i++) {
            if (lot.getPurchasedAt().isBefore(lots.get(i).getPurchasedAt())) {
                insertPos = i;
                break;
            }
        }
        lots.add(insertPos, lot);
    }

    public Money getRemainingSharesPurchasePrice() {
        return lots.stream()
                .map(l -> l.getUnitPrice().multiply(l.getRemainingShares()))
                .reduce(Money.ZERO, Money::add);
    }

    public Money getTheoreticSalePrice(Price currentPrice) {
        return lots.stream()
                .map(l -> currentPrice.multiply(l.getRemainingShares()))
                .reduce(Money.ZERO, Money::add);
    }

    public Money getUnrealizedGain(Price currentPrice) {
        return getTheoreticSalePrice(currentPrice).subtract(getRemainingSharesPurchasePrice());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Holding holding)) return false;
        return Objects.equals(id, holding.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
