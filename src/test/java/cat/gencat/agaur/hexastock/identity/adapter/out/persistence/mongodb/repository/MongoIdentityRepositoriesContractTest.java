package cat.gencat.agaur.hexastock.identity.adapter.out.persistence.mongodb.repository;

import cat.gencat.agaur.hexastock.identity.adapter.out.persistence.mongodb.springdatarepository.MongoSessionSpringDataRepository;
import cat.gencat.agaur.hexastock.identity.adapter.out.persistence.mongodb.springdatarepository.MongoUserSpringDataRepository;
import cat.gencat.agaur.hexastock.identity.application.port.out.AbstractIdentityPortsContractTest;
import cat.gencat.agaur.hexastock.identity.application.port.out.SessionPort;
import cat.gencat.agaur.hexastock.identity.application.port.out.UserPort;
import cat.gencat.agaur.hexastock.portfolio.adapter.out.persistence.mongodb.SharedMongoDBContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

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

    @Override @Test protected void user_roundTrip()       { super.user_roundTrip(); }
    @Override @Test protected void user_unknown()         { super.user_unknown(); }
    @Override @Test protected void user_emailIsUnique()   { super.user_emailIsUnique(); }
    @Override @Test protected void user_accentsCount()    { super.user_accentsCount(); }
    @Override @Test protected void session_roundTrip()    { super.session_roundTrip(); }
    @Override @Test protected void session_delete()       { super.session_delete(); }
}
