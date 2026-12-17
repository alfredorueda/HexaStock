package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.adapter.out.persistence.jpa;

import cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.adapter.out.persistence.mongodb.PortfolioDocument;

/** FORBIDDEN (rule 6b): the JPA adapter must not use the MongoDB adapter. */
public class JpaAdapterThatReadsMongo {

    private PortfolioDocument document;
}
