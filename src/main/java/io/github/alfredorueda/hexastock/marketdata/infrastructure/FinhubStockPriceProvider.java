package io.github.alfredorueda.hexastock.marketdata.infrastructure;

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

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Reads stock prices from the Finnhub REST API with Spring's {@link RestClient}.
 *
 * <p>Active only with the {@code finhub} Spring profile. It needs the
 * {@code finhub.api.url} and {@code finhub.api.key} properties.</p>
 *
 * <p><strong>Caching.</strong> {@code @Cacheable} keeps each quote in the
 * {@code stockPrices} cache (Caffeine, 5 minutes) under its ticker. Spring applies the
 * cache in a proxy around this bean, so only calls that come from another bean are
 * cached. {@code StockPriceService} calls {@link #fetchStockPrice(Ticker)} once per
 * ticker, so buy, sell and the holdings report all share the same cache.</p>
 *
 * <p>Errors become an {@link ExternalApiException}, which the web layer turns into
 * {@code 503 Service Unavailable}.</p>
 */
@Component
@Profile("finhub")
public class FinhubStockPriceProvider implements StockPriceProvider {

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
            throw new ExternalApiException("Error communicating with Finnhub API. Please check the value for finhubApiKey in application.properties", e);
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
                LocalDateTime.now().atZone(ZoneId.of("Europe/Madrid")).toInstant()
        );
    }
}
