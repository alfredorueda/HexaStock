package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;

import java.util.ArrayList;
import java.util.List;

import static jakarta.persistence.CascadeType.ALL;

@Entity
@Table(name = "holding")
public class HoldingJpaEntity {
    @Id 
    private String id;
    
    private String ticker;

    // @BatchSize: when multiple Holding proxies are in the persistence context,
    // Hibernate initializes up to 30 lots collections in a single
    // IN-clause query instead of issuing one SELECT per holding (N+1 → ⌈N/30⌉).
    @OneToMany(cascade = ALL, orphanRemoval = true)
    @JoinColumn(name = "holding_id")
    @OrderBy("purchasedAt ASC, purchaseOrder ASC")
    @BatchSize(size = 30)
    private List<LotJpaEntity> lots = new ArrayList<>();

    protected HoldingJpaEntity() {}
    
    public HoldingJpaEntity(String id, String ticker) {
        this.id = id;
        this.ticker = ticker;
    }

    public String getId() {
        return id;
    }
    
    public String getTicker() {
        return ticker;
    }
    
    public List<LotJpaEntity> getLots() {
        return lots;
    }

    public void setLots(List<LotJpaEntity> lots) {
        for (int i = 0; i < lots.size(); i++) {
            lots.get(i).setPurchaseOrder(i);
        }
        this.lots = lots;
    }
}
