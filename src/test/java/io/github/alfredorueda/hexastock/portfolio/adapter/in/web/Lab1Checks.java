package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.annotation.DirtiesContext;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;

/** Lab 1 control. Adapt the profile, properties, request and response format to your provider. */
@ActiveProfiles(value = {"test", "jpa", "finhub"}, inheritProfiles = false)
@DirtiesContext
class Lab1Checks extends AbstractPortfolioRestIntegrationTest {
    private static final WireMockServer provider = new WireMockServer(0);
    @Autowired CacheManager caches;
    private String id;

    @DynamicPropertySource
    static void providerSettings(DynamicPropertyRegistry settings) {
        provider.start();
        settings.add("finhub.api.url", provider::baseUrl);
        settings.add("finhub.api.key", () -> "local-only");
    }

    @AfterAll
    static void stopProvider() {
        provider.stop();
    }

    @BeforeEach
    void fundedAccount() {
        provider.resetAll();
        id = createPortfolio("Savings");
        deposit(id, 10_000);
    }

    private void respond(int status, String body) {
        caches.getCache("stockPrices").clear();
        provider.resetMappings();
        provider.stubFor(get(urlPathEqualTo("/quote"))
                .withQueryParam("symbol", equalTo("AAPL"))
                .withQueryParam("token", equalTo("local-only"))
                .willReturn(aResponse().withStatus(status)
                        .withHeader("Content-Type", "application/json").withBody(body)));
    }

    @Test
    void threeQuotesReachTheSale() {
        respond(200, "{\"c\":100}");
        buy(id, "AAPL", 10);
        respond(200, "{\"c\":120}");
        buy(id, "AAPL", 5);
        respond(200, "{\"c\":150}");
        sell(id, "AAPL", 12).statusCode(200)
                .body("proceeds", is(1800f), "costBasis", is(1240f), "profit", is(560f));
        provider.verify(3, getRequestedFor(urlPathEqualTo("/quote")));
        getPortfolio(id).body("balance", is(10200f));
        getHoldings(id).body("[0].remaining", is(3));
        getTransactions(id).body("$", hasSize(4));

        // The next sale cannot obtain a quote. Restore the provider before reading holdings.
        respond(503, "{}");
        sell(id, "AAPL", 1).statusCode(503);
        respond(200, "{\"c\":150}");
        getTransactions(id).body("$", hasSize(4));
        getPortfolio(id).body("balance", is(10200f));
        getHoldings(id).body("[0].remaining", is(3));
    }

    @ParameterizedTest
    @ValueSource(ints = {429, 503})
    void providerUnavailable(int status) {
        respond(status, "{}");
        failedPurchase();
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"c\":0}", "{\"c\":0.004}", "not-json"})
    void unusableQuote(String body) {
        respond(200, body);
        failedPurchase();
    }

    private void failedPurchase() {
        given().contentType(JSON).body(jsonTrade("AAPL", 1))
                .post("/api/portfolios/" + id + "/purchases").then().statusCode(503);
        provider.verify(getRequestedFor(urlPathEqualTo("/quote")));
        org.junit.jupiter.api.Assertions.assertTrue(provider.findAllUnmatchedRequests().isEmpty(),
                "The provider did not recognize the request. Check the URL, symbol and credentials.");
        getPortfolio(id).body("balance", is(10000f));
        getTransactions(id).body("$", hasSize(1));
        getHoldings(id).body("$", hasSize(0));
    }

    @Test
    void badTickerStaysLocal() {
        given().contentType(JSON).body(jsonTrade("!", 1))
                .post("/api/portfolios/" + id + "/purchases").then().statusCode(400);
        provider.verify(0, anyRequestedFor(anyUrl()));
    }
}
