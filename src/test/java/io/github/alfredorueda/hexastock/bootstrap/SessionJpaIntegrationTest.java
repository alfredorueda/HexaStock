package io.github.alfredorueda.hexastock.bootstrap;

import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Uses the same settings as the REST integration tests, so Spring reuses their context. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"test", "jpa", "mockfinhub"})
@DisplayName("Sessions with real transactions on MySQL")
class SessionJpaIntegrationTest extends AbstractSessionIntegrationTest {
}
