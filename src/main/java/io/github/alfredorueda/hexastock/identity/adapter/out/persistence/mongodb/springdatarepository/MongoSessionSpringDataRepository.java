package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.springdatarepository;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.document.SessionDocument;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MongoSessionSpringDataRepository extends MongoRepository<SessionDocument, String> {
}
