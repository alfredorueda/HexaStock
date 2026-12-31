package io.github.alfredorueda.hexastock.bootstrap;

import io.github.alfredorueda.hexastock.portfolio.application.port.in.CashManagementUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioLifecycleUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioStockOperationsUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.TransactionUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.SaleTransaction;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.ShareQuantity;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

/** Inherited by the MySQL and MongoDB suites. The test itself must not own a transaction. */
abstract class SaleRollbackContract {

    @MockitoSpyBean
    private TransactionPort records;

    @Test
    void failureAfterSavingTheSaleRollsBackBothWrites(
            @Autowired PortfolioLifecycleUseCase portfolios,
            @Autowired CashManagementUseCase cash,
            @Autowired PortfolioStockOperationsUseCase trading,
            @Autowired TransactionUseCase history) {
        var alice = UserId.of("user-alice");
        var id = portfolios.createPortfolio(alice, "Sale rollback").getId();
        var ticker = Ticker.of("AAPL");
        var one = ShareQuantity.of(1);
        cash.deposit(alice, id, Money.of("2000.00"));
        trading.buyStock(alice, id, ticker, one);
        var before = portfolios.getPortfolio(alice, id);
        var transactions = history.getTransactions(alice, id.value(), Optional.empty());
        assertThat(transactions).hasSize(2);

        var failure = new IllegalStateException("after recording the sale");
        doAnswer(call -> {
            call.callRealMethod();
            throw failure;
        }).when(records).save(any(SaleTransaction.class));

        assertThatThrownBy(() -> trading.sellStock(alice, id, ticker, one))
                .isSameAs(failure);

        var after = portfolios.getPortfolio(alice, id);
        assertThat(after.getBalance()).isEqualTo(before.getBalance());
        assertThat(after.getHolding(ticker).getTotalShares()).isEqualTo(one);
        assertThat(after.getHolding(ticker).getLots()).isEqualTo(before.getHolding(ticker).getLots());
        assertThat(history.getTransactions(alice, id.value(), Optional.empty()))
                .containsExactlyInAnyOrderElementsOf(transactions);
    }
}
