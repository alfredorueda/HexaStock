package io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.repository;

import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.springdatarepository.MongoSessionSpringDataRepository;
import io.github.alfredorueda.hexastock.identity.adapter.out.persistence.mongodb.springdatarepository.MongoUserSpringDataRepository;
import io.github.alfredorueda.hexastock.identity.application.port.out.AbstractIdentityPortsContractTest;
import io.github.alfredorueda.hexastock.identity.application.port.out.SessionPort;
import io.github.alfredorueda.hexastock.identity.application.port.out.UserPort;
import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.SharedMongoDBContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Runs the user and session contract against a real MongoDB, like the portfolio contract tests. */
@DataMongoTest
@Import({MongoUserRepository.class, MongoSessionRepository.class})
@ActiveProfiles("mongodb")
@DisplayName("MongoDB user and session repositories (Testcontainers MongoDB)")
class MongoIdentityRepositoriesContractTest extends AbstractIdentityPortsContractTest {

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.mongodb.uri", () -> SharedMongoDBContainer.INSTANCE.getReplicaSetUrl("testdb"));
    }

    @Autowired
    private MongoUserRepository userRepository;

    @Autowired
    private MongoSessionRepository sessionRepository;

    @Autowired
    private MongoUserSpringDataRepository users;

    @Autowired
    private MongoSessionSpringDataRepository sessions;

    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void cleanCollections() {
        users.deleteAll();
        sessions.deleteAll();
    }

    @Override
    protected UserPort userPort() {
        return userRepository;
    }

    @Override
    protected SessionPort sessionPort() {
        return sessionRepository;
    }

    @Test
    @DisplayName("MongoDB deletes a session when it expires")
    void expiredSessionsAreDeleted() {
        assertThat(mongoTemplate.indexOps("sessions").getIndexInfo())
                .filteredOn(index -> index.isIndexForFields(List.of("expiresAt"))).singleElement()
                .satisfies(index -> assertThat(index.getExpireAfter()).contains(Duration.ZERO));
    }

    @Override @Test protected void user_roundTrip()       { super.user_roundTrip(); }
    @Override @Test protected void user_unknown()         { super.user_unknown(); }
    @Override @Test protected void user_emailIsUnique()   { super.user_emailIsUnique(); }
    @Override @Test protected void user_accentsCount()    { super.user_accentsCount(); }
    @Override @Test protected void session_roundTrip()    { super.session_roundTrip(); }
    @Override @Test protected void session_delete()       { super.session_delete(); }
}
