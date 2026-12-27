package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetClosingPricesUseCase;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.HoldingPerformanceCalculator;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.ValueHistoryCalculator;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Clock;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * One user cannot read or change another user's portfolio, whatever use case they try.
 *
 * <p>Alice owns the portfolio and Bob knows its id. Every operation that names a portfolio
 * is in {@link Attempt}. ArchUnit rule 14 makes sure that a new one takes a user too.</p>
 */
@Tag("fast")
@DisplayName("Portfolios are private to their owner")
class PortfolioOwnershipTest {

    private static final UserId ALICE = UserId.of("user-alice");
    private static final UserId BOB = UserId.of("user-bob");
    private static final Ticker AAPL = Ticker.of("AAPL");

    private PortfolioPort portfolioPort;
    private TransactionPort transactionPort;
    private GetStockPriceUseCase getStockPriceUseCase;
    private GetClosingPricesUseCase getClosingPricesUseCase;
    private Portfolio alicesPortfolio;

    enum Attempt {
        OPEN {
            void run(PortfolioOwnershipTest t, UserId user, PortfolioId id) {
                new PortfolioLifecycleService(t.portfolioPort).getPortfolio(user, id);
            }
        },
        DEPOSIT {
            void run(PortfolioOwnershipTest t, UserId user, PortfolioId id) {
                new CashManagementService(t.portfolioPort, t.transactionPort).deposit(user, id, Money.of("1.00"));
            }
        },
        WITHDRAW {
            void run(PortfolioOwnershipTest t, UserId user, PortfolioId id) {
                new CashManagementService(t.portfolioPort, t.transactionPort).withdraw(user, id, Money.of("1.00"));
            }
        },
        BUY {
            void run(PortfolioOwnershipTest t, UserId user, PortfolioId id) {
                new PortfolioStockOperationsService(t.portfolioPort, t.getStockPriceUseCase, t.transactionPort)
                        .buyStock(user, id, AAPL, ShareQuantity.of(1));
            }
        },
        SELL {
            void run(PortfolioOwnershipTest t, UserId user, PortfolioId id) {
                new PortfolioStockOperationsService(t.portfolioPort, t.getStockPriceUseCase, t.transactionPort)
                        .sellStock(user, id, AAPL, ShareQuantity.of(1));
            }
        },
        READ_HISTORY {
            void run(PortfolioOwnershipTest t, UserId user, PortfolioId id) {
                new TransactionService(t.portfolioPort, t.transactionPort)
                        .getTransactions(user, id.value(), Optional.empty());
            }
        },
        READ_HOLDINGS {
            void run(PortfolioOwnershipTest t, UserId user, PortfolioId id) {
                new ReportingService(t.transactionPort, t.getStockPriceUseCase, t.portfolioPort,
                        new HoldingPerformanceCalculator()).getHoldingsPerformance(user, id.value());
            }
        },
        READ_VALUE_HISTORY {
            void run(PortfolioOwnershipTest t, UserId user, PortfolioId id) {
                new ValueHistoryService(t.portfolioPort, t.transactionPort, t.getClosingPricesUseCase,
                        new ValueHistoryCalculator(), Clock.systemUTC()).getValueHistory(user, id);
            }
        };

        abstract void run(PortfolioOwnershipTest t, UserId user, PortfolioId id);
    }

    @BeforeEach
    void setUp() {
        portfolioPort = mock(PortfolioPort.class);
        transactionPort = mock(TransactionPort.class);
        getStockPriceUseCase = mock(GetStockPriceUseCase.class);
        getClosingPricesUseCase = mock(GetClosingPricesUseCase.class);
        alicesPortfolio = Portfolio.create(ALICE, "Savings");
        alicesPortfolio.deposit(Money.of("1000.00"));
        alicesPortfolio.buy(AAPL, ShareQuantity.of(5), Price.of("100.00"));
        when(portfolioPort.getPortfolioById(alicesPortfolio.getId())).thenReturn(Optional.of(alicesPortfolio));
    }

    @ParameterizedTest
    @EnumSource(Attempt.class)
    @DisplayName("Another user gets 'not found', and nothing is read, priced or saved")
    void anotherUserIsTurnedAway(Attempt attempt) {
        PortfolioId id = alicesPortfolio.getId();

        assertThrows(PortfolioNotFoundException.class, () -> attempt.run(this, BOB, id));

        verify(portfolioPort, never()).savePortfolio(any());
        verifyNoInteractions(transactionPort, getStockPriceUseCase, getClosingPricesUseCase);
        assertEquals(Money.of("500.00"), alicesPortfolio.getBalance());
        assertEquals(ShareQuantity.of(5), alicesPortfolio.getHolding(AAPL).getTotalShares());
    }

    @ParameterizedTest
    @EnumSource(Attempt.class)
    @DisplayName("The answer is the same as for a portfolio that does not exist")
    void theAnswerRevealsNothing(Attempt attempt) {
        PortfolioId real = alicesPortfolio.getId();
        PortfolioId missing = PortfolioId.of("no-such-portfolio");
        when(portfolioPort.getPortfolioById(missing)).thenReturn(Optional.empty());

        String forReal = assertThrows(PortfolioNotFoundException.class,
                () -> attempt.run(this, BOB, real)).getMessage();
        String forMissing = assertThrows(PortfolioNotFoundException.class,
                () -> attempt.run(this, BOB, missing)).getMessage();

        assertEquals(forMissing.replace(missing.value(), "?"), forReal.replace(real.value(), "?"));
    }
}
