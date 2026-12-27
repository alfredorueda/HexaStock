package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.web;

import org.springframework.web.client.RestClient;

/**
 * FORBIDDEN (rule 7): a controller that asks Finnhub for a price with its own HTTP
 * client. Spring Web is allowed in a controller (rule 6), but calling an external
 * service is the job of a price provider in {@code infrastructure}.
 */
public class ControllerThatCallsFinnhubDirectly {

    private final RestClient finnhub = RestClient.create("https://finnhub.io/api/v1");

    public String quote(String ticker) {
        return finnhub.get().uri("/quote?symbol={ticker}", ticker).retrieve().body(String.class);
    }
}
