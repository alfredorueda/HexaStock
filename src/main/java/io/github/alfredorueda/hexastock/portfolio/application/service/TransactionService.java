package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.portfolio.application.port.in.TransactionUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * TransactionService implements the use case for retrieving transaction history.
 * 
 * <p>In hexagonal architecture terms, this is an <strong>application service</strong> that:
 * <ul>
 *   <li>Implements a primary port ({@link TransactionUseCase}) to be used by driving adapters</li>
 *   <li>Uses a secondary port ({@link TransactionPort}) to communicate with driven adapters for data access</li>
 * </ul>
 * </p>
 * 
 * <p>This service provides functionality to query and retrieve transaction history for portfolios,
 * allowing users to track their financial activities including:</p>
 * <ul>
 *   <li>Deposits and withdrawals</li>
 *   <li>Stock purchases</li>
 *   <li>Stock sales with profit/loss information</li>
 * </ul>
 * 
 * <p>Transaction history is crucial for:
 * <ul>
 *   <li>Performance analysis and reporting</li>
 *   <li>Audit trails for financial activities</li>
 *   <li>Educational analysis of recorded operations</li>
 * </ul>
 * </p>
 */

@Transactional
public class TransactionService implements TransactionUseCase {

    /**
     * The secondary port used to retrieve transaction records.
     */
    private final TransactionPort transactionPort;

    /**
     * Checks that the portfolio belongs to the user who asks for its history.
     */
    private final OwnedPortfolios ownedPortfolios;

    /**
     * Constructs a new TransactionService with the required secondary ports.
     * 
     * @param portfolioPort The port used to check who owns the portfolio
     * @param transactionPort The port for transaction data access operations
     */
    public TransactionService(PortfolioPort portfolioPort, TransactionPort transactionPort) {
        this.transactionPort = transactionPort;
        this.ownedPortfolios = new OwnedPortfolios(portfolioPort);
    }

    /**
     * Retrieves domain transaction records for the supplied portfolio identifier.
     * The portfolio is loaded first, because a transaction knows its portfolio but not
     * the owner. The current implementation ignores the optional type parameter. The
     * REST adapter maps the records to DTOs; this service returns domain values.
     *
     * @param user signed-in user
     * @param portfolioId portfolio identifier
     * @param type accepted but currently unused filter value
     * @return transaction records returned by the persistence port
     */
    @Override
    public List<Transaction> getTransactions(UserId user, String portfolioId, Optional<String> type) {
        PortfolioId id = ownedPortfolios.load(user, PortfolioId.of(portfolioId)).getId();
        return transactionPort.getTransactionsByPortfolioId(id);
    }
}
