package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.domain;

import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.domain.Quote;

/** FORBIDDEN (rule 10): a domain class that uses another feature. */
public class HoldingThatFetchesQuotes {

    private Quote quote;
}
