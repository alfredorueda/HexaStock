package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.mapper;

import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.jpa.entity.LotJpaEntity;
import io.github.alfredorueda.hexastock.portfolio.domain.Lot;
import io.github.alfredorueda.hexastock.portfolio.domain.LotId;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;

public final class LotMapper {

    private LotMapper() {
        // Utility class - prevent instantiation
    }

    public static Lot toModelEntity(LotJpaEntity jpaEntity) {
        return new Lot(
                LotId.of(jpaEntity.getId()),
                ShareQuantity.of(jpaEntity.getInitialStocks()),
                ShareQuantity.of(jpaEntity.getRemaining()),
                Price.of(jpaEntity.getUnitPrice()),
                jpaEntity.getPurchasedAt()
        );
    }

    public static LotJpaEntity toJpaEntity(Lot entity) {
        return new LotJpaEntity(
                entity.getId().value(),
                entity.getInitialShares().value(),
                entity.getRemainingShares().value(),
                entity.getUnitPrice().value(),
                entity.getPurchasedAt()
        );
    }
}