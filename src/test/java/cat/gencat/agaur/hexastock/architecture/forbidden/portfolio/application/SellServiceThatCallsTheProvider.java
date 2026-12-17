package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.application;

import cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.infrastructure.QuoteProvider;

/** FORBIDDEN (rule 11): portfolio code that skips the market-data service and calls a provider. */
public class SellServiceThatCallsTheProvider {

    private QuoteProvider provider;
}
