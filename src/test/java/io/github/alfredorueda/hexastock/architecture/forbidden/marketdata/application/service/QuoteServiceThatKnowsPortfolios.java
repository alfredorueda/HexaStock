package io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.application.service;

import io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.domain.PortfolioThatUsesSpring;

/** FORBIDDEN (rule 8): market data must not depend on portfolio. */
public class QuoteServiceThatKnowsPortfolios {

    private PortfolioThatUsesSpring portfolio;
}
