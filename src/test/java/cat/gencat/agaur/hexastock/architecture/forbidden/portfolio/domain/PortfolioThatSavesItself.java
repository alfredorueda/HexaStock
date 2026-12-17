package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.domain;

import cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.persistence.PortfolioTable;

/** FORBIDDEN (rule 4): an entity that saves itself through a repository. */
public class PortfolioThatSavesItself {

    private PortfolioTable table;
}
