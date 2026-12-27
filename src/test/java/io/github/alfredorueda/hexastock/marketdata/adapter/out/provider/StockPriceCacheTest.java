package io.github.alfredorueda.hexastock.marketdata.adapter.out.provider;

import com.github.tomakehurst.wiremock.junit5.WireMockRuntimeInfo;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import io.github.alfredorueda.hexastock.marketdata.application.port.out.StockPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.application.service.GetStockPriceService;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;
import java.util.Set;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The real Finnhub adapter behind Spring's cache, as in the application: the
 * {@code stockPrices} cache must answer repeated tickers both for a single lookup
 * (buy, sell) and for a set of tickers (holdings report).
 *
 * <p>The quotes come from WireMock, which counts the requests that reach the provider.</p>
 */
@Tag("fast")
@WireMockTest
@DisplayName("Stock price cache – single and set-based lookups")
class StockPriceCacheTest {

    private static final Ticker AAPL = Ticker.of("AAPL");
    private static final Ticker MSFT = Ticker.of("MSFT");

    private AnnotationConfigApplicationContext context;
    private GetStockPriceService service;

    @Configuration
    @EnableCaching
    static class CacheConfig {
        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("stockPrices");
        }
    }

    @BeforeEach
    void setUp(WireMockRuntimeInfo wmInfo) {
        stubQuote("AAPL", "175.50");
        stubQuote("MSFT", "410.25");

        context = new AnnotationConfigApplicationContext();
        context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("finnhub", Map.of(
                "finhub.api.key", "test-key",
                "finhub.api.url", wmInfo.getHttpBaseUrl())));
        context.register(CacheConfig.class);
        context.registerBean("stockPriceProvider", StockPriceProviderPort.class, FinhubStockPriceAdapter::new);
        context.refresh();
        // Wired as in SpringAppConfig: the service receives the (proxied) adapter bean.
        service = new GetStockPriceService(context.getBean(StockPriceProviderPort.class));
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    @DisplayName("a repeated set-based lookup reaches the provider once per ticker")
    void repeatedSetLookupIsServedFromTheCache() {
        Map<Ticker, StockPrice> first = service.getPrices(Set.of(AAPL, MSFT));
        Map<Ticker, StockPrice> second = service.getPrices(Set.of(AAPL, MSFT));

        assertThat(second).isEqualTo(first);
        verify(1, getRequestedFor(urlPathEqualTo("/quote")).withQueryParam("symbol", equalTo("AAPL")));
        verify(1, getRequestedFor(urlPathEqualTo("/quote")).withQueryParam("symbol", equalTo("MSFT")));
    }

    @Test
    @DisplayName("single and set-based lookups share the same cache entries")
    void singleAndSetLookupsShareTheCache() {
        StockPrice single = service.getPrice(AAPL);
        Map<Ticker, StockPrice> set = service.getPrices(Set.of(AAPL));

        assertThat(set).containsEntry(AAPL, single);
        verify(1, getRequestedFor(urlPathEqualTo("/quote")).withQueryParam("symbol", equalTo("AAPL")));
    }

    private static void stubQuote(String symbol, String price) {
        stubFor(get(urlPathEqualTo("/quote"))
                .withQueryParam("symbol", equalTo(symbol))
                .willReturn(okJson("{\"c\":" + price + ",\"d\":1.0,\"dp\":0.5,\"h\":1.0,\"l\":1.0,\"o\":1.0,\"pc\":1.0}")));
    }
}
