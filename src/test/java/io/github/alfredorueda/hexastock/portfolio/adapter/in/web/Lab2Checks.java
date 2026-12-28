package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.*;

@Import(PortfolioTradingRestIntegrationTest.FixedPriceConfiguration.class)
class Lab2Checks extends AbstractPortfolioRestIntegrationTest {
    @Autowired PortfolioTradingRestIntegrationTest.FixedPriceStockPriceAdapter prices;

    @BeforeEach
    void resetQuotes() {
        prices.clear();
    }

    private ValidatableResponse createWith(String jsonValue) {
        return given().contentType(JSON)
                .body("{\"name\":\"Savings\",\"lotSelectionPolicy\":" + jsonValue + "}")
                .post("/api/portfolios").then();
    }

    @Test
    void existingClientsUseFifo() {
        checkSales(createPortfolio("Savings"), 1260, 540, 130);
    }

    @ParameterizedTest
    @CsvSource({"FIFO,1260,540,130", "LIFO,1460,340,130", "HIFO,1480,320,110"})
    void saleAndNextSale(String policy, int cost, int profit, int nextCost) {
        String id = createWith("\"" + policy + "\"").statusCode(201).extract().path("id");
        checkSales(id, cost, profit, nextCost);
    }

    private void checkSales(String id, int cost, int profit, int nextCost) {
        deposit(id, 10_000);
        prices.enqueuePrices(Price.of("100"), Price.of("130"), Price.of("110"));
        buy(id, "AAPL", 10);
        buy(id, "AAPL", 8);
        buy(id, "AAPL", 5);
        // The fixed adapter falls back to 150 for all subsequent quotes.
        sell(id, "AAPL", 12).statusCode(200)
                .body("costBasis", is((float) cost), "profit", is((float) profit), "proceeds", is(1800f));
        getHoldings(id).body("[0].remaining", is(11));
        sell(id, "AAPL", 12).statusCode(409);
        getPortfolio(id).body("balance", is(9210f));
        getTransactions(id).body("$", hasSize(5));
        getHoldings(id).body("[0].remaining", is(11));
        sell(id, "AAPL", 1).statusCode(200).body("costBasis", is((float) nextCost));
        getHoldings(id).body("[0].remaining", is(10));
    }

    @ParameterizedTest
    @ValueSource(strings = {"FIFO", "LIFO", "HIFO"})
    void policySurvivesCreationAndReads(String policy) {
        String id = createWith("\"" + policy + "\"").statusCode(201)
                .body("lotSelectionPolicy", is(policy)).extract().path("id");
        getPortfolio(id).body("lotSelectionPolicy", is(policy));
        getAllPortfolios().body("find { it.id == '" + id + "' }.lotSelectionPolicy", is(policy));
    }

    @Test
    void omittedPolicyIsVisibleAsFifo() {
        given().contentType(JSON).body(jsonCreatePortfolio("Savings")).post("/api/portfolios")
                .then().statusCode(201).body("lotSelectionPolicy", is("FIFO"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"UNKNOWN\"", "\"\""})
    void invalidPolicyCreatesNothing(String jsonValue) {
        createWith(jsonValue).statusCode(400);
        getAllPortfolios().body("$", empty());
    }
}
