package io.github.alfredorueda.hexastock.portfolio.application.port.in;

import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

import java.util.List;
import java.util.Optional;

/**
 * TransactionUseCase defines the primary port for transaction history retrieval.
 * 
 * <p>In hexagonal architecture terms, this is a <strong>primary port</strong> (input port)
 * that defines how the outside world can interact with the application core for accessing
 * the financial transaction history. It encapsulates the use case of retrieving the
 * transaction records of a portfolio.</p>
 * 
 * <p>This interface is implemented by application services in the application layer and
 * used by driving adapters (like REST controllers) in the infrastructure layer.</p>
 * 
 * <p>Transaction history provides valuable information for:</p>
 * <ul>
 *   <li>Reviewing past financial activities</li>
 *   <li>Auditing portfolio changes</li>
 *   <li>Analyzing investment performance</li>
 *   <li>Supporting tax reporting requirements</li>
 * </ul>
 */
public interface TransactionUseCase {

    /**
     * Retrieves transactions for a specified portfolio.
     * 
     * <p>This method returns the transaction history for a portfolio, which can include
     * deposits, withdrawals, stock purchases, and stock sales.</p>
     * 
     * @param user The signed-in user
     * @param portfolioId The ID of the portfolio to retrieve transactions for
     * @param type Accepted but not used yet: transactions of every type are returned
     * @return A list of domain transactions representing the transaction history
     * @throws PortfolioNotFoundException if the user has no such portfolio
     */
    List<Transaction> getTransactions(UserId user, String portfolioId, Optional<String> type);
}
