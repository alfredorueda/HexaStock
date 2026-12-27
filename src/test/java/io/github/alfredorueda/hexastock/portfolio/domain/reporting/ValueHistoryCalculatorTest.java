package io.github.alfredorueda.hexastock.portfolio.domain.reporting;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.DepositTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.PurchaseTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.SaleTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.TransactionId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.WithdrawalTransaction;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The first week of 2026 is short enough to check every figure by hand. */
@Tag("fast")
@DisplayName("Value history")
class ValueHistoryCalculatorTest {

    private static final PortfolioId ID = PortfolioId.of("p-1");
    private static final Ticker AAPL = Ticker.of("AAPL");
    private static final Ticker KO = Ticker.of("KO");

    private static final LocalDate THURSDAY = LocalDate.of(2026, 1, 1);
    private static final LocalDate FRIDAY = THURSDAY.plusDays(1);
    private static final LocalDate SATURDAY = THURSDAY.plusDays(2);
    private static final LocalDate SUNDAY = THURSDAY.plusDays(3);
    private static final LocalDate MONDAY = THURSDAY.plusDays(4);

    private final ValueHistoryCalculator calculator = new ValueHistoryCalculator();

    @Test
    @DisplayName("A purchase does not change the value; from then on it follows the closing price")
    @SpecificationRef(value = "US-11.AC-2", level = TestLevel.DOMAIN, feature = "get-value-history.feature")
    void followsTheClosingPrice() {
        var history = calculator.closingValues(
                List.of(deposit(THURSDAY, "1000.00"), buy(FRIDAY, AAPL, 5, "100.00")),
                Map.of(AAPL, closes(Map.of(FRIDAY, "100.00", MONDAY, "112.00"))),
                MONDAY);

        assertEquals(List.of(
                closing(THURSDAY, "1000.00", "1000.00"),
                closing(FRIDAY, "1000.00", "1000.00"),
                closing(SATURDAY, "1000.00", "1000.00"),
                closing(SUNDAY, "1000.00", "1000.00"),
                closing(MONDAY, "1060.00", "1000.00")), history);
    }

    @Test
    @DisplayName("Money moved in or out changes the value and the net deposits by the same amount")
    @SpecificationRef(value = "US-11.AC-3", level = TestLevel.DOMAIN, feature = "get-value-history.feature")
    void separatesDepositsFromGains() {
        var history = calculator.closingValues(
                List.of(deposit(THURSDAY, "1000.00"), buy(THURSDAY, AAPL, 10, "50.00"),
                        deposit(FRIDAY, "300.00"), withdraw(SATURDAY, "200.00")),
                Map.of(AAPL, closes(Map.of(THURSDAY, "50.00", FRIDAY, "55.00"))),
                SATURDAY);

        assertEquals(List.of(
                closing(THURSDAY, "1000.00", "1000.00"),
                closing(FRIDAY, "1350.00", "1300.00"),
                closing(SATURDAY, "1150.00", "1100.00")), history);
    }

    @Test
    @DisplayName("Sold shares stop following the price, and other stocks go on")
    void soldSharesStopMoving() {
        var history = calculator.closingValues(
                List.of(deposit(THURSDAY, "1000.00"),
                        buy(THURSDAY, AAPL, 5, "100.00"), buy(THURSDAY, KO, 10, "20.00"),
                        sell(FRIDAY, AAPL, 5, "110.00", "50.00")),
                Map.of(AAPL, closes(Map.of(THURSDAY, "100.00", FRIDAY, "110.00", MONDAY, "500.00")),
                        KO, closes(Map.of(THURSDAY, "20.00", FRIDAY, "20.00", MONDAY, "21.00"))),
                MONDAY);

        assertEquals(closing(FRIDAY, "1050.00", "1000.00"), history.get(1));
        assertEquals(closing(MONDAY, "1060.00", "1000.00"), history.getLast());
    }

    @Test
    @DisplayName("The order of the transactions does not matter")
    void anyOrder() {
        List<Transaction> ordered = List.of(deposit(THURSDAY, "1000.00"),
                buy(THURSDAY, AAPL, 5, "100.00"), sell(FRIDAY, AAPL, 2, "100.00", "0.00"));
        var closes = Map.of(AAPL, closes(Map.of(THURSDAY, "101.00", FRIDAY, "102.00")));

        assertEquals(calculator.closingValues(ordered, closes, FRIDAY),
                calculator.closingValues(ordered.reversed(), closes, FRIDAY));
    }

    @Test
    @DisplayName("There is nothing to tell without transactions, or if they all came after the last day")
    @SpecificationRef(value = "US-11.AC-4", level = TestLevel.DOMAIN, feature = "get-value-history.feature")
    void empty() {
        assertEquals(List.of(), calculator.closingValues(List.of(), Map.of(), MONDAY));
        assertEquals(List.of(), calculator.closingValues(List.of(deposit(MONDAY, "10.00")), Map.of(), SUNDAY));
    }

    private static ClosingValue closing(LocalDate day, String value, String netDeposits) {
        return new ClosingValue(day, Money.of(value), Money.of(netDeposits));
    }

    private static NavigableMap<LocalDate, Price> closes(Map<LocalDate, String> prices) {
        var closes = new TreeMap<LocalDate, Price>();
        prices.forEach((day, price) -> closes.put(day, Price.of(price)));
        return closes;
    }

    private static LocalDateTime noon(LocalDate day) {
        return day.atTime(12, 0);
    }

    private static Transaction deposit(LocalDate day, String amount) {
        return new DepositTransaction(TransactionId.generate(), ID, Money.of(amount), noon(day));
    }

    private static Transaction withdraw(LocalDate day, String amount) {
        return new WithdrawalTransaction(TransactionId.generate(), ID, Money.of(amount), noon(day));
    }

    private static Transaction buy(LocalDate day, Ticker ticker, int quantity, String price) {
        var shares = ShareQuantity.of(quantity);
        return new PurchaseTransaction(TransactionId.generate(), ID, ticker, shares, Price.of(price),
                Price.of(price).multiply(shares), noon(day));
    }

    private static Transaction sell(LocalDate day, Ticker ticker, int quantity, String price, String profit) {
        var shares = ShareQuantity.of(quantity);
        return new SaleTransaction(TransactionId.generate(), ID, ticker, shares, Price.of(price),
                Price.of(price).multiply(shares), Money.of(profit), noon(day));
    }
}
