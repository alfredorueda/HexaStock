package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.application.port.in.GetQuoteUseCase;

/**
 * FORBIDDEN (rule 10): a portfolio controller that calls market data itself.
 * Only portfolio's application layer may use another feature.
 */
public class ControllerThatUsesQuoteUseCase {

    private GetQuoteUseCase quotes;
}
