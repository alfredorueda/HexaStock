package cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.application.service;

import cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.domain.PortfolioThatUsesSpring;

/** FORBIDDEN (rule 8): market data must not depend on portfolio. */
public class QuoteServiceThatKnowsPortfolios {

    private PortfolioThatUsesSpring portfolio;
}
