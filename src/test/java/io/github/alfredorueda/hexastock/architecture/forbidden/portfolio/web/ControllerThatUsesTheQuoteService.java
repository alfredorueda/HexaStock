package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.web;

import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.application.QuoteService;

/** FORBIDDEN (rule 13): a portfolio controller that calls another feature's service itself. */
public class ControllerThatUsesTheQuoteService {

    private QuoteService quotes;
}
