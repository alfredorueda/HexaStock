package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.adapter.out.persistence.jpa.PortfolioTable;

/** FORBIDDEN (rule 5): a controller that skips the use case and uses persistence directly. */
public class ControllerThatReadsTheDatabase {

    private PortfolioTable table;
}
