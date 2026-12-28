package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The shares of one stock (one ticker) inside a {@link Portfolio}.
 *
 * <p>A holding keeps one {@link Lot} per purchase, oldest first. <strong>The FIFO sale
 * rule lives here</strong>, in {@link #sell(ShareQuantity, Price)}: a sale takes shares
 * from the oldest lot first, then from the next one, and so on.</p>
 *
 * <p>Holding belongs to the Portfolio aggregate: only {@code Portfolio} calls
 * {@code buy} and {@code sell}, which is why they are package-private.</p>
 */
@Entity
@Table(name = "holding")
public class Holding {

    @Id
    private String id;

    private Ticker ticker;
    // Assign once per purchase under the portfolio lock. Sales never reuse an ordinal.
    private long nextPurchaseOrder;

    /**
     * The purchases of this stock that still have shares, oldest first.
     *
     * <p>FIFO depends on this order. New lots are appended at the end, and
     * {@code @OrderBy} loads the lots by purchase time, then by purchase order within this holding.</p>
     */
    // @BatchSize: when several holdings are in the persistence context, Hibernate
    // loads up to 30 lots collections with one IN query instead of one SELECT each.
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "holding_id")
    @OrderBy("purchasedAt ASC, purchaseOrder ASC")
    @BatchSize(size = 30)
    private List<Lot> lots = new ArrayList<>();

    protected Holding() {
        // for JPA
    }

    private Holding(String id, Ticker ticker) {
        this.id = Objects.requireNonNull(id, "Holding id must not be null");
        this.ticker = Objects.requireNonNull(ticker, "Ticker must not be null");
    }

    /**
     * Creates an empty holding for a stock, with a fresh id.
     */
    static Holding create(Ticker ticker) {
        return new Holding(UUID.randomUUID().toString(), ticker);
    }

    /**
     * Records a purchase as a new lot, at the end of the list (the newest).
     *
     * @param quantity the number of shares bought
     * @param unitPrice the price paid per share
     * @throws io.github.alfredorueda.hexastock.shared.domain.InvalidQuantityException if the total would exceed the share limit
     */
    void buy(ShareQuantity quantity, Price unitPrice) {
        getTotalShares().add(quantity); // check the total before changing any lots
        lots.add(Lot.create(quantity, unitPrice, nextPurchaseOrder));
        nextPurchaseOrder++;
    }

    /**
     * Sells shares with the FIFO (First-In, First-Out) rule.
     *
     * <p>It walks the lots from the oldest to the newest. From each lot it takes as many
     * shares as it still needs, adds their purchase cost to the cost basis, and removes
     * the lot when it is empty. Example: lots of 10 at 100 and 5 at 120; selling 12 takes
     * 10 at 100 and 2 at 120, so the cost basis is 1240.</p>
     *
     * @param quantity the number of shares to sell
     * @param sellPrice the current price per share
     * @return proceeds ({@code quantity × sellPrice}), cost basis and profit
     * @throws ConflictQuantityException if the holding has fewer shares than requested
     */
    SellResult sell(ShareQuantity quantity, Price sellPrice) {
        if (getTotalShares().isLessThan(quantity)) {
            throw new ConflictQuantityException(
                    "Not enough shares to sell. Available: " + getTotalShares().value()
                            + ", Requested: " + quantity.value());
        }

        Money proceeds = sellPrice.multiply(quantity);
        Money costBasis = Money.ZERO;
        ShareQuantity remaining = quantity;

        Iterator<Lot> iterator = lots.iterator();
        while (remaining.isPositive() && iterator.hasNext()) {
            Lot lot = iterator.next();
            ShareQuantity take = lot.getRemainingShares().min(remaining);
            costBasis = costBasis.add(lot.calculateCostBasis(take));
            lot.reduce(take);
            remaining = remaining.subtract(take);
            if (lot.isEmpty()) {
                iterator.remove(); // orphanRemoval deletes the lot row at commit
            }
        }

        return SellResult.of(proceeds, costBasis);
    }

    /** All shares still owned, adding up every lot. */
    public ShareQuantity getTotalShares() {
        return lots.stream()
                .map(Lot::getRemainingShares)
                .reduce(ShareQuantity.ZERO, ShareQuantity::add);
    }

    public String getId() {
        return id;
    }

    public Ticker getTicker() {
        return ticker;
    }

    /** Returns the lots, oldest first, as a read-only copy. */
    public List<Lot> getLots() {
        return List.copyOf(lots);
    }

    /** What the shares still owned cost when they were bought. */
    public Money getRemainingSharesPurchasePrice() {
        return lots.stream()
                .map(l -> l.getUnitPrice().multiply(l.getRemainingShares()))
                .reduce(Money.ZERO, Money::add);
    }

    /** What the shares still owned would be worth if sold now at {@code currentPrice}. */
    public Money getTheoreticSalePrice(Price currentPrice) {
        return lots.stream()
                .map(l -> currentPrice.multiply(l.getRemainingShares()))
                .reduce(Money.ZERO, Money::add);
    }

    /** Gain (or loss) on the shares still owned if they were sold now at {@code currentPrice}. */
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
