package cat.gencat.agaur.hexastock.portfolio.adapter.out.persistence.jpa.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static jakarta.persistence.CascadeType.ALL;

/**
 * PortfolioJpaEntity is a JPA entity representing the Portfolio domain model in the database.
 * 
 * <p>In hexagonal architecture terms, this class is part of the <strong>secondary adapter</strong> layer
 * (persistence infrastructure) that provides a database representation of the Portfolio aggregate root
 * from the domain model.</p>
 * 
 * <p>This entity:</p>
 * <ul>
 *   <li>Maps the Portfolio domain object to a relational database structure</li>
 *   <li>Maintains the parent-child relationship with Holdings through JPA associations</li>
 *   <li>Provides a clean separation between the domain model and persistence concerns</li>
 * </ul>
 * 
 * <p>The entity corresponds to the "portfolio" table in the database and maintains
 * a one-to-many relationship with {@link HoldingJpaEntity}, representing the
 * collection of stock holdings in a portfolio.</p>
 */
@Entity
@Table(name = "portfolio", indexes = @Index(name = "portfolio_owner", columnList = "ownerId"))
public class PortfolioJpaEntity {
    /**
     * The unique identifier of the portfolio.
     */
    @Id
    private String id;

    /**
     * The id of the user who owns the portfolio.
     */
    @Column(nullable = false)
    private String ownerId;

    /**
     * The name the owner gave it.
     */
    private String name;
    
    /**
     * The current cash balance of the portfolio.
     */
    private BigDecimal balance;
    
    /**
     * The timestamp when the portfolio was created.
     */
    private LocalDateTime createdAt;

    /**
     * The collection of stock holdings in this portfolio.
     * 
     * <p>This establishes a one-to-many relationship with HoldingJpaEntity, where
     * portfolio_id is the foreign key in the holding table. The cascade type ALL
     * ensures that operations on the portfolio (like save or delete) are propagated
     * to its holdings.</p>
     */
    // @BatchSize: when multiple Portfolio proxies are in the persistence context,
    // Hibernate initialises up to 30 holdings collections in a single
    // IN-clause query instead of issuing one SELECT per portfolio (N+1 → ⌈N/30⌉).
    @OneToMany(cascade = ALL, orphanRemoval = true)
    @JoinColumn(name = "portfolio_id")
    @BatchSize(size = 30)
    private Set<HoldingJpaEntity> holdings = new HashSet<>();

    /**
     * Protected default constructor required by JPA.
     */
    protected PortfolioJpaEntity() {}

    /**
     * Constructs a new PortfolioJpaEntity with the specified properties.
     * 
     * @param id The unique identifier of the portfolio
     * @param ownerId The id of the user who owns it
     * @param name The name the owner gave it
     * @param balance The initial cash balance
     * @param createdAt The timestamp when the portfolio was created
     */
    public PortfolioJpaEntity(String id, String ownerId, String name, BigDecimal balance, LocalDateTime createdAt) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.balance = balance;
        this.createdAt = createdAt;
    }

    // Getters
    /**
     * Returns the unique identifier of the portfolio.
     * 
     * @return The portfolio ID
     */
    public String getId() {
        return id;
    }
    
    /**
     * Returns the id of the user who owns the portfolio.
     * 
     * @return The owner's user id
     */
    public String getOwnerId() {
        return ownerId;
    }

    /**
     * Returns the name that the owner gave the portfolio.
     * 
     * @return The name of the portfolio
     */
    public String getName() {
        return name;
    }
    
    /**
     * Returns the current cash balance of the portfolio.
     * 
     * @return The cash balance
     */
    public BigDecimal getBalance() {
        return balance;
    }
    
    /**
     * Returns the timestamp when the portfolio was created.
     * 
     * @return The creation timestamp
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
    
    /**
     * Returns the collection of stock holdings in this portfolio.
     * 
     * @return The set of HoldingJpaEntity objects
     */
    public Set<HoldingJpaEntity> getHoldings() {
        return holdings;
    }
    
    /**
     * Checks if the portfolio has any holdings.
     * 
     * @return true if the portfolio has no holdings, false otherwise
     */
    public boolean isEmpty() {
        return holdings.isEmpty();
    }

    /**
     * Sets the collection of holdings for this portfolio.
     * 
     * @param holdings The set of HoldingJpaEntity objects to set
     */
    public void setHoldings(Set<HoldingJpaEntity> holdings) {
        this.holdings = holdings;
    }
}
