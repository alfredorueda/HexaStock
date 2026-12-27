package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application;

import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.infrastructure.QuoteProvider;

/** FORBIDDEN (rule 12): portfolio code that skips the market-data service and calls a provider. */
public class SellServiceThatCallsTheProvider {

    private QuoteProvider provider;
}
