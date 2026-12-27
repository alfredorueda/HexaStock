package io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.repository;

import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.mapper.TransactionDocumentMapper;
import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.springdatarepository.MongoTransactionSpringDataRepository;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * MongoDB implementation of {@link TransactionPort}.
 */
@Component
@Profile("mongodb")
public class MongoTransactionRepository implements TransactionPort {

    private final MongoTransactionSpringDataRepository mongoSpringDataRepository;

    public MongoTransactionRepository(MongoTransactionSpringDataRepository mongoSpringDataRepository) {
        this.mongoSpringDataRepository = mongoSpringDataRepository;
    }

    @Override
    public List<Transaction> getTransactionsByPortfolioId(PortfolioId portfolioId) {
        return mongoSpringDataRepository.findAllByPortfolioIdOrderByCreatedAtAsc(portfolioId.value()).stream()
                .map(TransactionDocumentMapper::toModelEntity)
                .toList();
    }

    @Override
    public void save(Transaction transaction) {
        mongoSpringDataRepository.insert(TransactionDocumentMapper.toDocument(transaction));
    }
}
