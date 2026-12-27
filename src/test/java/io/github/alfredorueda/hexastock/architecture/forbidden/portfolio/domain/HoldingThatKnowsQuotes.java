package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.domain;

import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.domain.Quote;

/** FORBIDDEN (rule 13): an entity that uses another feature. Only services may do that. */
public class HoldingThatKnowsQuotes {

    private Quote lastQuote;
}
