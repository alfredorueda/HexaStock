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
 * Tests the real {@link FinhubStockPriceProvider} against WireMock, a local fake of the
 * Finnhub REST API, so no network access or API key is needed.
 *
 * <p>The error messages are checked word for word: the web layer sends them to the
 * client as the {@code detail} of a {@code 503} Problem Detail.</p>
 */
@Tag("fast")
@WireMockTest
@DisplayName("FinhubStockPriceProvider – WireMock integration tests")
class FinhubStockPriceProviderTest {

    private static final Ticker AAPL = Ticker.of("AAPL");

    private static final String INVALID_RESPONSE =
            "Invalid response from Finnhub API: missing or malformed price data";
    private static final String COMMUNICATION_ERROR =
            "Error communicating with Finnhub API. Please check the value for finhubApiKey in application.properties";

    private FinhubStockPriceProvider provider;

    @BeforeEach
    void setUp(WireMockRuntimeInfo wmInfo) {
        provider = new FinhubStockPriceProvider();
        // Outside Spring there is no @Value injection, so the test sets the fields itself.
        ReflectionTestUtils.setField(provider, "finhubApiKey", "test-key");
        ReflectionTestUtils.setField(provider, "finhubApiUrl", wmInfo.getHttpBaseUrl());
    }

    @Test
    @DisplayName("parses a valid Finnhub quote response")
    void validResponse() {
        stubFor(get(urlPathEqualTo("/quote"))
                .withQueryParam("symbol", equalTo("AAPL"))
                .withQueryParam("token", equalTo("test-key"))
                .willReturn(okJson("""
                        {"c":175.50,"d":2.5,"dp":1.44,"h":177.0,"l":174.0,"o":175.0,"pc":173.0}
                        """)));

        StockPrice result = provider.fetchStockPrice(Ticker.of("AAPL"));

        assertThat(result.ticker()).isEqualTo(Ticker.of("AAPL"));
        assertThat(result.price().value().doubleValue()).isEqualTo(175.50);
        assertThat(result.time()).isNotNull();
    }

    @Test
    @DisplayName("throws ExternalApiException when price field 'c' is missing")
    void missingPriceField() {
        stubFor(get(urlPathEqualTo("/quote"))
                .willReturn(okJson("""
                        {"d":2.5,"dp":1.44}
                        """)));

        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class)
                .hasMessage(INVALID_RESPONSE);
    }

    @Test
    @DisplayName("throws ExternalApiException when price field 'c' is not a number")
    void priceFieldIsNotANumber() {
        stubFor(get(urlPathEqualTo("/quote"))
                .willReturn(okJson("""
                        {"c":"175.50"}
                        """)));

        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class)
                .hasMessage(INVALID_RESPONSE);
    }

    @Test
    @DisplayName("throws ExternalApiException on server error")
    void throwsOnServerError() {
        stubFor(get(urlPathEqualTo("/quote"))
                .willReturn(serverError()));

        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class)
                .hasMessage(COMMUNICATION_ERROR);
    }

    @Test
    @DisplayName("throws ExternalApiException when response is null-like")
    void nullJsonBody() {
        stubFor(get(urlPathEqualTo("/quote"))
                .willReturn(okJson("null")));

        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class)
                .hasMessage(INVALID_RESPONSE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1e400"})
    void unusableQuoteIsAProviderFailure(String price) {
        stubFor(get(urlPathEqualTo("/quote")).willReturn(okJson("{\"c\":" + price + "}")));
        assertThatThrownBy(() -> provider.fetchStockPrice(AAPL))
                .isInstanceOf(ExternalApiException.class);
    }
}
