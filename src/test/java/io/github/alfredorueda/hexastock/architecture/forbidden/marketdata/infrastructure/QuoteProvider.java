package io.github.alfredorueda.hexastock.architecture.forbidden.marketdata.infrastructure;

import org.springframework.web.client.RestClient;

/**
 * Helper for the forbidden examples: stands for a price provider.
 *
 * <p>ALLOWED (rules 6 and 7): a price provider in {@code infrastructure} may use
 * Spring's HTTP client to call an external service.</p>
 */
public class QuoteProvider {

    private final RestClient client = RestClient.create("https://finnhub.io/api/v1");
}
