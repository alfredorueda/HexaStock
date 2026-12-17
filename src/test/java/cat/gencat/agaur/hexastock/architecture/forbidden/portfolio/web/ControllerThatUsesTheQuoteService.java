package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.web;

import cat.gencat.agaur.hexastock.architecture.forbidden.marketdata.application.QuoteService;

/** FORBIDDEN (rule 12): a portfolio controller that calls another feature's service itself. */
public class ControllerThatUsesTheQuoteService {

    private QuoteService quotes;
}
