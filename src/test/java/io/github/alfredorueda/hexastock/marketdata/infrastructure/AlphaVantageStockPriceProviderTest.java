package io.github.alfredorueda.hexastock.marketdata.infrastructure;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests the real {@link AlphaVantageStockPriceProvider} against WireMock, a local fake of
 * the Alpha Vantage REST API, so no network access or API key is needed.
 *
 * <p>The error messages are checked word for word: the web layer sends them to the
 * client as the {@code detail} of a {@code 503} Problem Detail.</p>
 */
@Tag("fast")
@WireMockTest
@DisplayName("AlphaVantageStockPriceProvider – WireMock integration tests")
class AlphaVantageStockPriceProviderTest {

    private static final Ticker AAPL = Ticker.of("AAPL");

    private static final String INVALID_RESPONSE =
            "Invalid response from Alpha Vantage API: missing or malformed price data";
    private static final String COMMUNICATION_ERROR =
            "Error communicating with Alpha Vantage API. Please check the value for alphaVantage.api.key in application.properties";
    private static final String UNPARSABLE_PRICE =
            "Could not parse price from Alpha Vantage response";

    private AlphaVantageStockPriceProvider provider;

    @BeforeEach
    void setUp(WireMockRuntimeInfo wmInfo) {
        provider = new AlphaVantageStockPriceProvider();
        // Outside Spring there is no @Value injection, so the test sets the fields itself.
        ReflectionTestUtils.setField(provider, "apiKey", "test-key");
        ReflectionTestUtils.setField(provider, "baseUrl", wmInfo.getHttpBaseUrl());
        ReflectionTestUtils.setField(provider, "timeout", 5000);
    }

    @Test
    @DisplayName("parses a valid Alpha Vantage Global Quote response")
    void validResponse() {
        stubFor(get(urlPathEqualTo("/"))
                .withQueryParam("function", equalTo("GLOBAL_QUOTE"))
                .withQueryParam("symbol", equalTo("AAPL"))
                .withQueryParam("apikey", equalTo("test-key"))
                .willReturn(okJson("""
                        {
                          "Global Quote": {
                            "01. symbol": "AAPL",
                            "02. open": "175.00",
                            "05. price": "178.25",
                            "08. previous close": "174.50"
                          }
                        }
                        """)));

        StockPrice result = provider.fetchStockPrice(Ticker.of("AAPL"));

        assertThat(result.ticker()).isEqualTo(Ticker.of("AAPL"));
        assertThat(result.price().value().doubleValue()).isEqualTo(178.25);
        assertThat(result.time()).isNotNull();
    }

    @Test
    @DisplayName("throws ExternalApiException when 'Global Quote' is missing")
    void missingGlobalQuote() {
        stubFor(get(urlPathEqualTo("/"))
                .willReturn(okJson("""
                        {"Information": "Rate limit reached"}
                        """)));

        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class)
                .hasMessage(INVALID_RESPONSE);
    }

    @Test
    @DisplayName("throws ExternalApiException when '05. price' is missing")
    void missingPriceField() {
        stubFor(get(urlPathEqualTo("/"))
                .willReturn(okJson("""
                        {"Global Quote": {"01. symbol": "AAPL"}}
                        """)));

        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class)
                .hasMessage(INVALID_RESPONSE);
    }

    @Test
    @DisplayName("throws ExternalApiException on server error")
    void throwsOnServerError() {
        stubFor(get(urlPathEqualTo("/"))
                .willReturn(serverError()));

        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class)
                .hasMessage(COMMUNICATION_ERROR);
    }

    @Test
    @DisplayName("throws ExternalApiException when price is not a number")
    void invalidPriceFormat() {
        stubFor(get(urlPathEqualTo("/"))
                .willReturn(okJson("""
                        {"Global Quote": {"05. price": "not-a-number"}}
                        """)));

        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class)
                .hasMessage(UNPARSABLE_PRICE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"0.004\"", "{}", "[]"})
    void unusableQuoteIsAProviderFailure(String price) {
        stubFor(get(urlPathEqualTo("/")).willReturn(okJson("{\"Global Quote\":{\"05. price\":" + price + "}}")));
        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class);
    }
}
