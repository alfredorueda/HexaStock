package cat.gencat.agaur.hexastock.portfolio.application;

import cat.gencat.agaur.hexastock.portfolio.domain.Portfolio;
import cat.gencat.agaur.hexastock.portfolio.domain.Transaction;
import cat.gencat.agaur.hexastock.portfolio.persistence.PortfolioRepository;
import cat.gencat.agaur.hexastock.portfolio.persistence.TransactionRepository;
import cat.gencat.agaur.hexastock.shared.application.RetryOnWriteConflict;
import cat.gencat.agaur.hexastock.shared.domain.Money;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deposits and withdrawals.
 *
 * <p>Every method follows the same steps, inside one database transaction that this
 * service owns ({@code @Transactional}):</p>
 * <ol>
 *   <li>load the portfolio and lock its row;</li>
 *   <li>ask the portfolio to do the operation (the entity checks the rules);</li>
 *   <li>record the operation in the transaction history.</li>
 * </ol>
 *
 * <p>There is no {@code portfolios.save(portfolio)}: the portfolio was loaded in this
 * transaction, so JPA tracks it and writes its new balance at commit (dirty checking).</p>
 */
@Service
public class CashManagementService {

    private final PortfolioRepository portfolios;
    private final TransactionRepository transactions;

    public CashManagementService(PortfolioRepository portfolios, TransactionRepository transactions) {
        this.portfolios = portfolios;
        this.transactions = transactions;
    }

    /**
     * @throws PortfolioNotFoundException if there is no portfolio with this id
     * @throws cat.gencat.agaur.hexastock.shared.domain.InvalidAmountException if the amount is not positive
     */
    @Transactional
    @RetryOnWriteConflict
    public void deposit(String portfolioId, Money amount) {
        Portfolio portfolio = lockPortfolio(portfolioId);
        portfolio.deposit(amount);
        transactions.save(Transaction.createDeposit(portfolioId, amount));
    }

    /**
     * @throws PortfolioNotFoundException if there is no portfolio with this id
     * @throws cat.gencat.agaur.hexastock.shared.domain.InvalidAmountException if the amount is not positive
     * @throws cat.gencat.agaur.hexastock.portfolio.domain.InsufficientFundsException if the balance is too small
     */
    @Transactional
    @RetryOnWriteConflict
    public void withdraw(String portfolioId, Money amount) {
        Portfolio portfolio = lockPortfolio(portfolioId);
        portfolio.withdraw(amount);
        transactions.save(Transaction.createWithdrawal(portfolioId, amount));
    }

    private Portfolio lockPortfolio(String portfolioId) {
        return portfolios.findByIdForUpdate(portfolioId)
                .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
    }
}
