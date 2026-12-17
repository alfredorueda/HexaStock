package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.application.service;

import cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.adapter.out.provider.QuoteProvider;

/** FORBIDDEN (rule 9): portfolio must use GetStockPriceUseCase, not a market-data adapter. */
public class SellServiceThatCallsTheProvider {

    private QuoteProvider provider;
}
