package io.github.alfredorueda.hexastock.bootstrap;

import io.github.alfredorueda.hexastock.portfolio.adapter.out.persistence.mongodb.SharedMongoDBContainer;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles({"test", "mongodb", "mockfinhub"})
@DisplayName("Sessions with real transactions on MongoDB")
class SessionMongoIntegrationTest extends AbstractSessionIntegrationTest {

    @DynamicPropertySource
    static void mongoProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.mongodb.uri", () -> SharedMongoDBContainer.INSTANCE.getReplicaSetUrl("sessions"));
    }
}
