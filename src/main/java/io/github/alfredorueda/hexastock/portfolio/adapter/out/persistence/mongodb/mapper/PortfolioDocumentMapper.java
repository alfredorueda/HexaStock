package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.mapper;

import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.document.PortfolioDocument;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

import java.util.List;
import java.util.Optional;

public final class PortfolioDocumentMapper {

    private PortfolioDocumentMapper() {
    }

    public static Portfolio toModelEntity(PortfolioDocument doc) {
        Portfolio portfolio = new Portfolio(
                PortfolioId.of(doc.getId()),
                UserId.of(doc.getOwnerId()),
                doc.getName(),
                Money.of(doc.getBalance()),
                doc.getCreatedAt()
        );

        Optional.ofNullable(doc.getHoldings())
                .orElseGet(List::of)
                .stream()
                .map(HoldingDocumentMapper::toModelEntity)
                .forEach(portfolio::addHolding);

        return portfolio;
    }

    public static PortfolioDocument toDocument(Portfolio entity) {
        return toDocument(entity, null);
    }

    public static PortfolioDocument toDocument(Portfolio entity, Long version) {
        return new PortfolioDocument(
                entity.getId().value(),
                entity.getOwner().value(),
                entity.getName(),
                entity.getBalance().amount(),
                entity.getCreatedAt(),
                entity.getHoldings().stream().map(HoldingDocumentMapper::toDocument).toList(),
                version
        );
    }
}
