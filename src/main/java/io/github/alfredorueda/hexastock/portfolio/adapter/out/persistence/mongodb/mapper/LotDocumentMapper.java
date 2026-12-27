package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.mapper;

import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.document.LotDocument;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.portfolio.domain.Lot;
import io.github.alfredorueda.hexastock.portfolio.domain.LotId;

public final class LotDocumentMapper {

    private LotDocumentMapper() {
    }

    public static Lot toModelEntity(LotDocument doc) {
        return new Lot(
                LotId.of(doc.getId()),
                ShareQuantity.of(doc.getInitialShares()),
                ShareQuantity.of(doc.getRemainingShares()),
                Price.of(doc.getUnitPrice()),
                doc.getPurchasedAt()
        );
    }

    public static LotDocument toDocument(Lot entity) {
        return new LotDocument(
                entity.getId().value(),
                entity.getInitialShares().value(),
                entity.getRemainingShares().value(),
                entity.getUnitPrice().value(),
                entity.getPurchasedAt()
        );
    }
}
