package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.portfolio.persistence.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Reads the transaction history of a portfolio.
 */
@Service
public class TransactionService {

    private final TransactionRepository transactions;

    public TransactionService(TransactionRepository transactions) {
        this.transactions = transactions;
    }

    /**
     * Returns the transactions of a portfolio.
     *
     * <p>Two limits, the same as in the hexagonal version: the {@code type} filter is
     * accepted but not applied yet, and an unknown portfolio id gives an empty list
     * rather than a 404.</p>
     *
     * @param portfolioId the portfolio id
     * @param type accepted but currently unused filter value
     * @return the transactions, in the order the database returns them
     */
    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactions(String portfolioId, Optional<String> type) {
        return transactions.findByPortfolioId(portfolioId).stream()
                .map(TransactionResponse::from)
                .toList();
    }
}
