package cat.gencat.agaur.hexastock.identity.adapter.out.persistence.mongodb.springdatarepository;

import cat.gencat.agaur.hexastock.identity.adapter.out.persistence.mongodb.document.UserDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MongoUserSpringDataRepository extends MongoRepository<UserDocument, String> {

    Optional<UserDocument> findByEmail(String email);
}
