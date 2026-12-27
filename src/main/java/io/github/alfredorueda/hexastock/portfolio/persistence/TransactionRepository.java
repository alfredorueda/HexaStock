package io.github.alfredorueda.hexastock.portfolio.persistence;

import io.github.alfredorueda.hexastock.portfolio.domain.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Saves and reads the transaction history of the portfolios.
 */
public interface TransactionRepository extends JpaRepository<Transaction, String> {

    /**
     * All the transactions of one portfolio.
     *
     * <p>The query has no {@code ORDER BY}, exactly like the hexagonal version, so the
     * order of the list is whatever the database returns.</p>
     *
     * @param portfolioId the portfolio id
     * @return its transactions; an empty list if there are none (or no such portfolio)
     */
    List<Transaction> findByPortfolioId(String portfolioId);
}
