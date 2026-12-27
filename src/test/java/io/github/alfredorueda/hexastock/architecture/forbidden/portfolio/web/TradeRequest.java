package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.web;

/** Helper for the forbidden examples: stands for the body of an HTTP request. */
public record TradeRequest(String ticker, int quantity) {
}
