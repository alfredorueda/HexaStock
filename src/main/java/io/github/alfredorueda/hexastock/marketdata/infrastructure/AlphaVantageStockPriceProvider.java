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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Reads stock prices from the Alpha Vantage REST API with Spring's {@link RestClient}.
 *
 * <p>Active only with the {@code alphaVantage} Spring profile. It works like
 * {@link FinhubStockPriceProvider}, with Alpha Vantage's URL, JSON format and
 * properties ({@code alphaVantage.api.base-url}, {@code alphaVantage.api.key},
 * {@code alphaVantage.api.timeout}). Quotes are cached the same way.</p>
 */
@Component
@Profile("alphaVantage")
public class AlphaVantageStockPriceProvider implements StockPriceProvider {
    @Value("${alphaVantage.api.key}")
    private String apiKey;
    @Value("${alphaVantage.api.base-url}")
    private String baseUrl;
    @Value("${alphaVantage.api.timeout:5000}")
    private int timeout;

    // Throttles outbound API calls to avoid hitting free-tier rate limits.
    // We intentionally sleep the current thread before performing the request.
    // NOTE: If you move to reactive/non-blocking I/O in the future, replace this with a non-blocking delay.
    private static final long THROTTLE_MS = 500L;
    private void throttle() {
        try {
            Thread.sleep(THROTTLE_MS);
        } catch (InterruptedException _) {
            // Restore the interrupted status so higher-level code can react if needed.
            Thread.currentThread().interrupt();
            // Optionally log the interruption; we do NOT rethrow to avoid breaking the call path.
        }
    }

    private static final String GLOBAL_QUOTE_FIELD = "Global Quote";

    /**
     * Fetches the current price for a given stock ticker from the Alpha Vantage API.
     *
     * @param ticker The ticker symbol of the stock to get the price for
     * @return A StockPrice object containing the current price and related information
     * @throws ExternalApiException if there is an error communicating with the Alpha Vantage API or the response is invalid
     */
    @Override
    @Cacheable(cacheNames = "stockPrices", key = "#ticker.value()", sync = true)
    public StockPrice fetchStockPrice(Ticker ticker) {
        // Throttle to stay within free-tier rate limits (Alpha Vantage).
        throttle();

        // Alpha Vantage endpoint for real-time quote
        String url = String.format("%s?function=GLOBAL_QUOTE&symbol=%s&apikey=%s", baseUrl, ticker.value(), apiKey);
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        RestClient restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
        JsonNode responseJson;
        try {
            responseJson = restClient.get()
                .uri(url)
                .retrieve()
                .body(JsonNode.class);
            if (responseJson == null || responseJson.get(GLOBAL_QUOTE_FIELD) == null || responseJson.get(GLOBAL_QUOTE_FIELD).get("05. price") == null) {
                throw new ExternalApiException("Invalid response from Alpha Vantage API: missing or malformed price data");
            }
        } catch (ExternalApiException e) {
            throw e; // keep the precise message above
        } catch (Exception e) {
            throw new ExternalApiException("Error communicating with Alpha Vantage API. Please check the value for alphaVantage.api.key in application.properties", e);
        }
        Price price;
        try {
            price = Price.of(new BigDecimal(responseJson.get(GLOBAL_QUOTE_FIELD).get("05. price").asString()));
        } catch (JacksonException | NumberFormatException | InvalidAmountException e) {
            throw new ExternalApiException("Could not parse price from Alpha Vantage response", e);
        }
        return new StockPrice(
                ticker,
                price,
                LocalDateTime.now().atZone(ZoneId.of("Europe/Madrid")).toInstant()
        );
    }
}
