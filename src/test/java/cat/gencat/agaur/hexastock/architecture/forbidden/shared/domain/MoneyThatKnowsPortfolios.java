package cat.gencat.agaur.hexastock.architecture.forbidden.shared.domain;

import cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.domain.PortfolioThatUsesSpring;

/** FORBIDDEN (rule 11): the shared kernel must not depend on a feature. */
public class MoneyThatKnowsPortfolios {

    private PortfolioThatUsesSpring portfolio;
}
