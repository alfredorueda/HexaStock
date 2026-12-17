package cat.gencat.agaur.hexastock.architecture.forbidden.watchlist.application;

import cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.infrastructure.QuoteProvider;

/** FORBIDDEN (rule 12): a brand-new feature that reaches into another feature's provider. */
public class WatchlistServiceThatCallsTheQuoteProvider {

    private QuoteProvider provider;
}
