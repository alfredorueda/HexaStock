package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.web;

/** Helper for the forbidden examples: stands for the body of an HTTP request. */
public record TradeRequest(String ticker, int quantity) {
}
