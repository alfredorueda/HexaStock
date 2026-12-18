package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.application.service;

import cat.gencat.agaur.hexastock.portfolio.domain.Portfolio;

/** BREAKS rule 13 through a method reference: it copies holdings into another portfolio for free. */
public class ServiceThatCopiesHoldings {

    void copy(Portfolio from, Portfolio to) {
        from.getHoldings().forEach(to::addHolding);
    }
}
