package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.ApiUser;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

/** Two real users against the running API: one cannot see or touch what belongs to the other. */
@DisplayName("Portfolio ownership through the API")
class PortfolioOwnershipRestIntegrationTest extends AbstractPortfolioRestIntegrationTest {

    /** Owned by {@code user}, who sends every request that does not name somebody else. */
    String portfolioId;

    ApiUser stranger;

    @BeforeEach
    void createPortfolioOfTheOwner() {
        portfolioId = createPortfolio("Savings");
        deposit(portfolioId, 10_000);
        buy(portfolioId, "AAPL", 5);
        stranger = ApiUser.signUp();
    }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource(delimiter = '|', value = {
            "GET  |               | {}",
            "GET  | /holdings     | {}",
            "GET  | /transactions | {}",
            "GET  | /value-history | {}",
            "POST | /deposits     | {\"amount\": 100}",
            "POST | /withdrawals  | {\"amount\": 100}",
            "POST | /purchases    | {\"ticker\": \"AAPL\", \"quantity\": 1}",
            "POST | /sales        | {\"ticker\": \"AAPL\", \"quantity\": 1}"
    })
    @DisplayName("a stranger gets 404 on every operation, and the portfolio does not change")
    void strangerGets404(String method, String operation, String body) {
        String path = "/api/portfolios/" + portfolioId + (operation == null ? "" : operation);
        float balance = getPortfolio(portfolioId).extract().path("balance");

        ValidatableResponse answer = stranger.request().body(body).request(method, path).then();

        answer.statusCode(404)
                .body("title", equalTo("Portfolio Not Found"))
                .body("detail", containsString(portfolioId));
        getPortfolio(portfolioId).body("balance", equalTo(balance));
        getTransactions(portfolioId).body("$", hasSize(2));
        getHoldings(portfolioId).body("[0].remaining", equalTo(5));
    }

    @Test
    @DisplayName("each user lists only their own portfolios")
    void eachUserListsTheirOwn() {
        String strangers = stranger.request().body(jsonCreatePortfolio("Trading")).post("/api/portfolios")
                .then().statusCode(201).extract().path("id");

        getAllPortfolios().body("id", equalTo(List.of(portfolioId)));
        stranger.request().get("/api/portfolios")
                .then().statusCode(200).body("id", equalTo(List.of(strangers)));
    }

    @Test
    @DisplayName("an owner named in the request is ignored: the owner is the user who sends it")
    void ownerInTheBodyIsIgnored() {
        stranger.request().body("{\"name\": \"Gift\", \"owner\": \"somebody-else\", \"ownerId\": \"somebody-else\"}")
                .post("/api/portfolios").then().statusCode(201);

        stranger.request().get("/api/portfolios").then().body("name", equalTo(List.of("Gift")));
        getAllPortfolios().body("$", hasSize(1));
    }
}
