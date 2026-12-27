package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetClosingPricesUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.ClosingValue;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.ValueHistoryCalculator;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.DepositTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.PurchaseTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.TransactionId;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@Tag("fast")
@DisplayName("ValueHistoryService")
class ValueHistoryServiceTest {

    private static final UserId ALICE = UserId.of("user-alice");
    private static final Ticker AAPL = Ticker.of("AAPL");
    private static final Ticker KO = Ticker.of("KO");

    /** 23:30 on March 9 in UTC is already March 10 in Madrid. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-09T23:30:00Z"), ZoneId.of("Europe/Madrid"));
    private static final LocalDate TODAY = LocalDate.of(2026, 3, 10);
    private static final LocalDate YESTERDAY = TODAY.minusDays(1);

    private final PortfolioPort portfolioPort = mock(PortfolioPort.class);
    private final TransactionPort transactionPort = mock(TransactionPort.class);
    private final GetClosingPricesUseCase closingPrices = mock(GetClosingPricesUseCase.class);
    private final ValueHistoryService service = new ValueHistoryService(
            portfolioPort, transactionPort, closingPrices, new ValueHistoryCalculator(), CLOCK);

    private PortfolioId id;

    @BeforeEach
    void setUp() {
        Portfolio portfolio = Portfolio.create(ALICE, "Savings");
        id = portfolio.getId();
        when(portfolioPort.getPortfolioById(id)).thenReturn(Optional.of(portfolio));
    }

    @Test
    @DisplayName("Asks for the prices of each stock once, from its first purchase to yesterday")
    @SpecificationRef(value = "US-11.AC-1", level = TestLevel.DOMAIN, feature = "get-value-history.feature")
    void asksOnlyForWhatItNeeds() {
        LocalDate first = TODAY.minusDays(3);
        when(transactionPort.getTransactionsByPortfolioId(id)).thenReturn(List.of(
                deposit(TODAY.minusDays(5)),
                buy(AAPL, TODAY.minusDays(2)), buy(AAPL, first), buy(AAPL, YESTERDAY), buy(KO, TODAY)));
        when(closingPrices.getClosingPrices(AAPL, first, YESTERDAY))
                .thenReturn(new TreeMap<>(Map.of(first, Price.of("10.00"), YESTERDAY, Price.of("11.00"))));

        List<ClosingValue> history = service.getValueHistory(ALICE, id);

        assertEquals(5, history.size());
        assertEquals(new ClosingValue(YESTERDAY, Money.of("1003.00"), Money.of("1000.00")), history.getLast());
        // KO was bought today, which has not closed: its price is not needed.
        verify(closingPrices).getClosingPrices(AAPL, first, YESTERDAY);
        verifyNoMoreInteractions(closingPrices);
    }

    @Test
    @DisplayName("A portfolio with only cash needs no prices, so it works with any provider")
    void cashNeedsNoPrices() {
        when(transactionPort.getTransactionsByPortfolioId(id)).thenReturn(List.of(deposit(YESTERDAY)));

        assertEquals(List.of(new ClosingValue(YESTERDAY, Money.of("1000.00"), Money.of("1000.00"))),
                service.getValueHistory(ALICE, id));
        verifyNoInteractions(closingPrices);
    }

    private Transaction deposit(LocalDate day) {
        return new DepositTransaction(TransactionId.generate(), id, Money.of("1000.00"), day.atTime(9, 0));
    }

    private Transaction buy(Ticker ticker, LocalDate day) {
        return new PurchaseTransaction(TransactionId.generate(), id, ticker, ShareQuantity.of(1), Price.of("10.00"),
                Money.of("10.00"), day.atTime(10, 0));
    }
}
