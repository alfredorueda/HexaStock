package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.domain;

import cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.domain.Quote;

/** FORBIDDEN (rule 12): an entity that uses another feature. Only services may do that. */
public class HoldingThatKnowsQuotes {

    private Quote lastQuote;
}
