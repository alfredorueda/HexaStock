package io.github.alfredorueda.hexastock.architecture.forbidden.watchlist.application.service;

import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.application.service.QuoteServiceThatKnowsPortfolios;

/** FORBIDDEN (rule 9): a brand-new feature that reaches into another feature's service. */
public class WatchlistServiceThatCallsQuoteInternals {

    private QuoteServiceThatKnowsPortfolios quotes;
}
