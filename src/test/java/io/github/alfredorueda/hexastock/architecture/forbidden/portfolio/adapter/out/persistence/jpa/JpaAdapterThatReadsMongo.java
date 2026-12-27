package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.adapter.out.persistence.jpa;

import io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.adapter.out.persistence.mongodb.PortfolioDocument;

/** FORBIDDEN (rule 6b): the JPA adapter must not use the MongoDB adapter. */
public class JpaAdapterThatReadsMongo {

    private PortfolioDocument document;
}
