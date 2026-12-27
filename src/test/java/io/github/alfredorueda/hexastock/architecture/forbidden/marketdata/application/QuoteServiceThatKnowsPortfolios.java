package io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.application;

import io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.domain.PortfolioThatUsesSpring;

/** FORBIDDEN (rules 11 and 15): market data must not depend on portfolio. */
public class QuoteServiceThatKnowsPortfolios {

    private PortfolioThatUsesSpring portfolio;
}
