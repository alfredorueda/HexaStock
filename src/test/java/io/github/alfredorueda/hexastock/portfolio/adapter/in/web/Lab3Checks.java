package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.ApiUser;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.context.TestPropertySource;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;

/** The example API from Lab 3. Adapt route and field names if your team documents alternatives. */
@TestPropertySource(properties = "watchlist.sentinel.enabled=false")
class Lab3Checks extends AbstractPortfolioRestIntegrationTest {
    private static final String LISTS = "/api/watchlists";
    private static final String SAVINGS = "{\"ownerName\":\"Alice\",\"name\":\"Savings\"}";

    @Test
    void anonymousRequestsNeedSignIn() {
        ApiUser.anonymous().body(SAVINGS).post(LISTS).then()
                .statusCode(401).body("title", is("Sign In Required"));
    }

    private String create() {
        return given().contentType(JSON).body(SAVINGS).post(LISTS).then()
                .statusCode(201).body("id", not(emptyOrNullString())).extract().path("id");
    }

    private ValidatableResponse read(String id) {
        return given().get(LISTS + "/" + id).then().statusCode(200);
    }

    private String alert(String ticker, String threshold) {
        return "{\"ticker\":\"" + ticker + "\",\"threshold\":" + threshold + "}";
    }

    private ValidatableResponse add(String id, String json) {
        return given().contentType(JSON).body(json).post(LISTS + "/" + id + "/alerts").then();
    }

    @Test
    void lifecycleAndIdempotentActivation() {
        String id = create();
        String path = LISTS + "/" + id;
        read(id).body("id", is(id), "ownerName", is("Alice"), "name", is("Savings"),
                "alerts", empty(), "active", is(true));
        for (int i = 0; i < 2; i++) {
            given().delete(path + "/activation").then().statusCode(204).body(emptyString());
            read(id).body("active", is(false));
        }
        for (int i = 0; i < 2; i++) {
            given().put(path + "/activation").then().statusCode(204).body(emptyString());
            read(id).body("active", is(true));
        }
        given().delete(path).then().statusCode(204).body(emptyString());
        given().get(path).then().statusCode(404).body("title", is("Watchlist Not Found"));
        given().delete(path).then().statusCode(404).body("title", is("Watchlist Not Found"));
    }

    @Test
    void uniquenessAndBothRemovalRoutes() {
        String id = create();
        String path = LISTS + "/" + id + "/alerts/AAPL";
        add(id, alert("AAPL", "150.00")).statusCode(201);
        add(id, alert("AAPL", "150")).statusCode(409).body("title", is("Duplicate Alert"));
        add(id, alert("AAPL", "140")).statusCode(201);
        add(id, alert("MSFT", "150")).statusCode(201);
        read(id).body("alerts", hasSize(3));
        given().delete(path + "/150").then().statusCode(204).body(emptyString());
        given().delete(path + "/150").then().statusCode(404).body("title", is("Alert Not Found"));
        read(id).body("alerts", hasSize(2), "alerts.find { it.ticker == 'AAPL' }.threshold", anyOf(is(140), is(140f)));
        add(id, alert("AAPL", "130")).statusCode(201);
        given().delete(path).then().statusCode(204).body(emptyString());
        given().delete(path).then().statusCode(404).body("title", is("Alert Not Found"));
        read(id).body("alerts", hasSize(1), "alerts[0].ticker", is("MSFT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"ownerName\":\"  \",\"name\":\"Savings\"}",
            "{\"ownerName\":\"Alice\",\"name\":null}", "{\"ownerName\":\"Alice\",\"name\":\" \"}"})
    void invalidNames(String json) {
        given().contentType(JSON).body(json).post(LISTS).then()
                .statusCode(400).body("title", is("Invalid Watchlist"));
    }

    @Test
    void validationAndRounding() {
        String id = create();
        add(id, alert("!", "150")).statusCode(400);
        add(id, "{\"ticker\":\"AAPL\"}").statusCode(400).body("title", is("Invalid Amount"));
        for (String value : new String[]{"null", "-1", "0", "0.004"}) {
            add(id, alert("AAPL", value)).statusCode(400).body("title", is("Invalid Amount"));
        }
        read(id).body("alerts", empty());
        add(id, alert("AAPL", "0.005")).statusCode(201);
        read(id).body("alerts", hasSize(1), "alerts[0].threshold", is(0.01f));
    }

    private CompletableFuture<Integer> edit(HttpClient client, String id, String amount) {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + LISTS + "/" + id + "/alerts"))
                .timeout(Duration.ofSeconds(15)).header("Authorization", "Bearer " + user.accessToken())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(alert("AAPL", amount))).build();
        return client.sendAsync(request, HttpResponse.BodyHandlers.discarding()).thenApply(HttpResponse::statusCode);
    }

    // Overlapping HTTP requests complement the coordinated database test in section 3.
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void twoEdits(boolean duplicate) {
        String id = create();
        try (var client = HttpClient.newHttpClient()) {
            var first = edit(client, id, "150");
            var second = edit(client, id, duplicate ? "150.00" : "140");
            assertThat(new int[]{first.join(), second.join()}).containsExactlyInAnyOrder(201, duplicate ? 409 : 201);
        }
        read(id).body("alerts", hasSize(duplicate ? 1 : 2));
    }
}
