package io.github.alfredorueda.hexastock.architecture.forbidden.watchlist.application;

import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.infrastructure.QuoteProvider;

/** FORBIDDEN (rule 12): a brand-new feature that reaches into another feature's provider. */
public class WatchlistServiceThatCallsTheQuoteProvider {

    private QuoteProvider provider;
}
