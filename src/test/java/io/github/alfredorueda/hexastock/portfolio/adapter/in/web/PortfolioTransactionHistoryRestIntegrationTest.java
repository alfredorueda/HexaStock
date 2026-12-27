package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.*;

/**
 * Integration tests for retrieving transaction history (US-08).
 *
 * <p>Verifies that the transaction history endpoint returns the expected
 * transaction records after portfolio operations (deposits, purchases, etc.).</p>
 */
@DisplayName("Transaction History Integration Tests (US-08)")
class PortfolioTransactionHistoryRestIntegrationTest extends AbstractPortfolioRestIntegrationTest {

    @Nested
    @DisplayName("When portfolio has transactions")
    class WhenPortfolioHasTransactions {

        String portfolioId;

        @BeforeEach
        void setUp() {
            portfolioId = createPortfolio("TransactionUser");
            deposit(portfolioId, 10_000);
            buy(portfolioId, "AAPL", 5);
        }

        @Test
        @DisplayName("GET transactions returns all transactions for the portfolio")
        @SpecificationRef(value = "US-08.AC-1", level = TestLevel.INTEGRATION, feature = "get-transaction-history.feature")
        void getTransactions_returnsAllTransactions() {
            getTransactions(portfolioId)
                    .body("type", containsInAnyOrder("DEPOSIT", "PURCHASE"));
        }

        @Test
        @DisplayName("GET transactions with type=PURCHASE returns every type: the parameter is ignored")
        @SpecificationRef(value = "US-08.AC-2", level = TestLevel.INTEGRATION, feature = "get-transaction-history.feature")
        void getTransactions_withTypeParameter_returnsEveryType() {
            getTransactions(portfolioId, "PURCHASE")
                    .body("type", containsInAnyOrder("DEPOSIT", "PURCHASE"));
        }
    }

    @Test
    @DisplayName("The value history starts tomorrow: today has not closed yet")
    @SpecificationRef(value = "US-11.AC-4", level = TestLevel.INTEGRATION, feature = "get-value-history.feature")
    void valueHistory_isEmptyOnTheFirstDay() {
        String portfolioId = createPortfolio("NewSaver");
        deposit(portfolioId, 10_000);
        buy(portfolioId, "AAPL", 5);

        RestAssured.get("/api/portfolios/" + portfolioId + "/value-history")
            .then()
                .statusCode(200)
                .body("size()", equalTo(0));
    }

    @Test
    @DisplayName("A provider without past prices says so")
    @SpecificationRef(value = "US-12.AC-4", level = TestLevel.INTEGRATION, feature = "get-closing-prices.feature")
    void closingPrices_areNotInvented() {
        RestAssured.get("/api/stocks/AAPL/closing-prices?from=2026-01-02&to=2026-01-05")
            .then()
                .statusCode(501)
                .body("title", equalTo("Price History Unavailable"));
    }
}
