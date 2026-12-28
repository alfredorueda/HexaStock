package io.github.alfredorueda.hexastock.marketdata.adapter.out.provider;

import io.github.alfredorueda.hexastock.marketdata.application.port.out.StockPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.InvalidAmountException;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;

import java.time.Instant;

/**
 * FinhubStockPriceAdapter implements the stock price provider port by connecting to the Finnhub API using Spring Boot's RestClient.
 *
 * <p>This project is pedagogical and demonstrates Domain-Driven Design (DDD) and Hexagonal Architecture. The domain use cases only need to know "what" (getting a stock price) without caring "how" (HTTP, JSON/XML, which provider). These adapters belong to the infrastructure layer and implement the port to fetch stock prices from external providers. Spring profiles make it easy to switch between providers without changing domain logic. Separating domain needs from infrastructure details improves maintainability, testability, and flexibility.</p>
 *
 * <p>In hexagonal architecture terms, this is a <strong>secondary adapter</strong> (driven adapter)
 * that implements a secondary port ({@link StockPriceProviderPort}) to connect the application
 * core with an external service - in this case, the Finnhub financial API.</p>
 *
 * <p>This adapter:</p>
 * <ul>
 *   <li>Connects to the Finnhub API using Spring Boot's RestClient (no external Finnhub client library)</li>
 *   <li>Retrieves real-time stock quotes for requested ticker symbols synchronously</li>
 *   <li>Uses configuration properties for the API base URL and key</li>
 *   <li>Converts the external API response into the domain's {@link StockPrice} model</li>
 *   <li>Handles errors and invalid responses gracefully</li>
 * </ul>
 *
 * <p>The adapter is only active when the "finhub" Spring profile is enabled,
 * allowing the application to switch between different stock price providers
 * (like this one or a mock implementation) based on the runtime environment.</p>
 */
@Component
@Profile("finhub")
public class FinhubStockPriceAdapter implements StockPriceProviderPort {

    @Value("${finhub.api.key}")
    private String finhubApiKey;

    @Value("${finhub.api.url}")
    private String finhubApiUrl;

    private static final long THROTTLE_MS = 500L;

    private void throttle() {
        try {
            Thread.sleep(THROTTLE_MS);
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    @Cacheable(cacheNames = "stockPrices", key = "#ticker.value()", sync = true)
    public StockPrice fetchStockPrice(Ticker ticker) {
        throttle();

        String url = String.format("%s/quote?symbol=%s&token=%s", finhubApiUrl, ticker.value(), finhubApiKey);

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5_000);
        factory.setReadTimeout(5_000);

        RestClient restClient = RestClient.builder()
                .baseUrl(finhubApiUrl)
                .requestFactory(factory)
                .build();

        JsonNode quoteJson;
        try {
            quoteJson = restClient.get()
                    .uri(url)
                    .retrieve()
                    .body(JsonNode.class);

            if (quoteJson == null || quoteJson.get("c") == null || !quoteJson.get("c").isNumber()) {
                throw new ExternalApiException("Invalid response from Finnhub API: missing or malformed price data");
            }
        } catch (ExternalApiException e) {
            throw e; // keep the precise message above
        } catch (Exception e) {
            throw new ExternalApiException("Error communicating with Finnhub API. Check the environment variable FINNHUB_API_KEY", e);
        }

        Price price;
        try {
            price = Price.of(quoteJson.get("c").decimalValue());
        } catch (JacksonException | NumberFormatException | InvalidAmountException e) {
            throw new ExternalApiException("Could not parse price from Finnhub response", e);
        }
        return new StockPrice(
                ticker,
                price,
                Instant.now()
        );
    }
}
