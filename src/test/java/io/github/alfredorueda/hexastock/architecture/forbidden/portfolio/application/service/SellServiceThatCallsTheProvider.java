package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application.service;

import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.adapter.out.provider.QuoteProvider;

/** FORBIDDEN (rule 9): portfolio must use GetStockPriceUseCase, not a market-data adapter. */
public class SellServiceThatCallsTheProvider {

    private QuoteProvider provider;
}
