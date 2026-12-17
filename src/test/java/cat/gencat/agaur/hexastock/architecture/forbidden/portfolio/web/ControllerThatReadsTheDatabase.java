package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.web;

import cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.persistence.PortfolioTable;

/** FORBIDDEN (rule 2): a controller that skips the service and uses a repository directly. */
public class ControllerThatReadsTheDatabase {

    private PortfolioTable table;
}
