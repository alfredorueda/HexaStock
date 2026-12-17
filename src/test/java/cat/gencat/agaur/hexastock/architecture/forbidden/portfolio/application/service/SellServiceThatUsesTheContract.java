package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.application.service;

import cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.application.port.in.GetQuoteUseCase;

/** ALLOWED: application code that uses another feature through its public use case. */
public class SellServiceThatUsesTheContract {

    private GetQuoteUseCase quotes;
}
