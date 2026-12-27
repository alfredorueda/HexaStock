package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.web;

import io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.persistence.PortfolioTable;

/** FORBIDDEN (rule 2): a controller that skips the service and uses a repository directly. */
public class ControllerThatReadsTheDatabase {

    private PortfolioTable table;
}
