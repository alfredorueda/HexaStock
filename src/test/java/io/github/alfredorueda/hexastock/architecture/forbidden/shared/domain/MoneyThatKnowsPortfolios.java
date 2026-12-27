package io.github.alfredorueda.hexastock.architecture.forbidden.shared.domain;

import io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.domain.PortfolioThatUsesSpring;

/** FORBIDDEN (rule 11): the shared kernel must not depend on a feature. */
public class MoneyThatKnowsPortfolios {

    private PortfolioThatUsesSpring portfolio;
}
