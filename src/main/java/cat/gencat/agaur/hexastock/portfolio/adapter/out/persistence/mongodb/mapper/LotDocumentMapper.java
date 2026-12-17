package cat.gencat.agaur.hexastock.portfolio.adapter.out.persistence.mongodb.mapper;

import cat.gencat.agaur.hexastock.portfolio.adapter.out.persistence.mongodb.document.LotDocument;
import cat.gencat.agaur.hexastock.shared.domain.Price;
import cat.gencat.agaur.hexastock.shared.domain.ShareQuantity;
import cat.gencat.agaur.hexastock.portfolio.domain.Lot;
import cat.gencat.agaur.hexastock.portfolio.domain.LotId;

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
