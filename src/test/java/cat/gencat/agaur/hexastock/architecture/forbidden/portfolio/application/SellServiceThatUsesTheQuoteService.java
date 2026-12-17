package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.application;

import cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.application.QuoteService;
import cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.domain.Quote;

/** ALLOWED (rules 12 and 13): a service that uses another feature's service and domain. */
public class SellServiceThatUsesTheQuoteService {

    private QuoteService quotes;

    public Quote lastQuote() {
        return null;
    }
}
