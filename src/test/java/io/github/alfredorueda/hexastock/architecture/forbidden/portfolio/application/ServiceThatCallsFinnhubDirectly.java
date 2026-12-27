package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application;

import org.springframework.web.client.RestClient;

/**
 * FORBIDDEN (rules 6 and 7): a portfolio service that asks Finnhub for a price with its
 * own HTTP client. It skips {@code StockPriceService} and the quote cache; prices come
 * from the market-data feature.
 */
public class ServiceThatCallsFinnhubDirectly {

    private final RestClient finnhub = RestClient.create("https://finnhub.io/api/v1");

    public String quote(String ticker) {
        return finnhub.get().uri("/quote?symbol={ticker}", ticker).retrieve().body(String.class);
    }
}
