package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.shared.application.RetryOnWriteConflict;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.CashManagementUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import jakarta.transaction.Transactional;

/**
 * Application service for cash management operations: depositing and withdrawing funds.
 *
 * <p>In hexagonal architecture terms, this is an <strong>application service</strong> that:
 * <ul>
 *   <li>Implements a primary port ({@link CashManagementUseCase}) to be used by driving adapters</li>
 *   <li>Uses secondary ports ({@link PortfolioPort} and {@link TransactionPort}) to communicate with driven adapters</li>
 * </ul>
 * </p>
 *
 * <p>This service was extracted from the former {@code PortfolioManagementService} together with
 * {@link PortfolioLifecycleService} to improve Interface Segregation.</p>
 *
 * @see PortfolioLifecycleService
 */
@Transactional
public class CashManagementService implements CashManagementUseCase {

    private final PortfolioPort portfolioPort;
    private final TransactionPort transactionPort;
    private final OwnedPortfolios ownedPortfolios;

    public CashManagementService(PortfolioPort portfolioPort, TransactionPort transactionPort) {
        this.portfolioPort = portfolioPort;
        this.transactionPort = transactionPort;
        this.ownedPortfolios = new OwnedPortfolios(portfolioPort);
    }

    @Override
    @RetryOnWriteConflict
    public void deposit(UserId user, PortfolioId portfolioId, Money amount) {
        Portfolio portfolio = ownedPortfolios.load(user, portfolioId);
        portfolio.deposit(amount);
        portfolioPort.savePortfolio(portfolio);

        Transaction transaction = Transaction.createDeposit(portfolioId, amount);
        transactionPort.save(transaction);
    }

    @Override
    @RetryOnWriteConflict
    public void withdraw(UserId user, PortfolioId portfolioId, Money amount) {
        Portfolio portfolio = ownedPortfolios.load(user, portfolioId);
        portfolio.withdraw(amount);
        portfolioPort.savePortfolio(portfolio);

        Transaction transaction = Transaction.createWithdrawal(portfolioId, amount);
        transactionPort.save(transaction);
    }
}
