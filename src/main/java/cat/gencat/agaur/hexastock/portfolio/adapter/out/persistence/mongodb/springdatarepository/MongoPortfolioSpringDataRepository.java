package cat.gencat.agaur.hexastock.portfolio.adapter.out.persistence.mongodb.springdatarepository;

import cat.gencat.agaur.hexastock.portfolio.adapter.out.persistence.mongodb.document.PortfolioDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MongoPortfolioSpringDataRepository extends MongoRepository<PortfolioDocument, String> {

    List<PortfolioDocument> findByOwnerId(String ownerId);
}
