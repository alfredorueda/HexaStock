package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application;

import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.application.QuoteService;
import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.domain.Quote;

/** ALLOWED (rules 12 and 13): a service that uses another feature's service and domain. */
public class SellServiceThatUsesTheQuoteService {

    private QuoteService quotes;

    public Quote lastQuote() {
        return null;
    }
}
