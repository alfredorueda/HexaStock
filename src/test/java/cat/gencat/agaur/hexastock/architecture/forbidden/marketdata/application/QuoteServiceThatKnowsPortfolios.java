package cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.application;

import cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.domain.PortfolioThatUsesSpring;

/** FORBIDDEN (rules 11 and 15): market data must not depend on portfolio. */
public class QuoteServiceThatKnowsPortfolios {

    private PortfolioThatUsesSpring portfolio;
}
