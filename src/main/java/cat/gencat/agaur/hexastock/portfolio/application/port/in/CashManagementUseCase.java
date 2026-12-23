package cat.gencat.agaur.hexastock.portfolio.application.port.in;

import cat.gencat.agaur.hexastock.shared.domain.Money;
import cat.gencat.agaur.hexastock.portfolio.domain.PortfolioId;
import cat.gencat.agaur.hexastock.shared.domain.InvalidAmountException;
import cat.gencat.agaur.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import cat.gencat.agaur.hexastock.shared.domain.UserId;

/**
 * Primary port for cash management operations: depositing and withdrawing funds.
 *
 * <p>In hexagonal architecture terms, this is a <strong>driving port</strong> (input port)
 * that defines how the outside world can interact with the application core for
 * cash management within a portfolio.</p>
 *
 * <p>This interface was extracted from the former {@code PortfolioManagementUseCase}
 * to satisfy the <strong>Interface Segregation Principle</strong>: clients that only
 * need cash operations are not forced to depend on portfolio lifecycle methods.</p>
 *
 * @see PortfolioLifecycleUseCase
 */
public interface CashManagementUseCase {

    /**
     * Deposits money into a portfolio's cash balance.
     *
     * @param user The signed-in user
     * @param portfolioId The ID of the portfolio to deposit into
     * @param amount The amount of money to deposit
     * @throws PortfolioNotFoundException if the user has no such portfolio
     * @throws cat.gencat.agaur.hexastock.portfolio.domain.InsufficientFundsException if the deposit amount is not positive
     */
    void deposit(UserId user, PortfolioId portfolioId, Money amount);

    /**
     * Withdraws money from a portfolio's cash balance.
     *
     * @param user The signed-in user
     * @param portfolioId The ID of the portfolio to withdraw from
     * @param amount The amount of money to withdraw
     * @throws PortfolioNotFoundException if the user has no such portfolio
     * @throws InvalidAmountException if the withdrawal amount is not positive
     * @throws cat.gencat.agaur.hexastock.portfolio.domain.InsufficientFundsException if there are insufficient funds for the withdrawal
     */
    void withdraw(UserId user, PortfolioId portfolioId, Money amount);
}
