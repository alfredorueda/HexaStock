package io.github.alfredorueda.hexastock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlMapFactoryBean;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.io.FileSystemResource;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"test", "jpa", "mockfinhub"})
class OpenApiContractTest {

    @Test
    void swaggerAndTheBookAgreeOnResponseCodes(@LocalServerPort int port) {
        var spec = new YamlMapFactoryBean();
        spec.setResources(new FileSystemResource("doc/openapi.yaml"));
        var actual = ApiUser.anonymous().port(port).get("/api-docs")
                .then().statusCode(200).extract().jsonPath().getMap("paths");
        assertThat(responseCodes(actual))
                .isEqualTo(responseCodes((Map<?, ?>) spec.getObject().get("paths")));
    }

    private static Map<String, Set<?>> responseCodes(Map<?, ?> paths) {
        Map<String, Set<?>> result = new TreeMap<>();
        paths.forEach((path, item) -> {
            // Standalone lab features (e.g. /api/watchlists) have their own contracts.
            if (path.toString().matches("/api/(auth|portfolios|stocks)(/.*)?")) {
                ((Map<?, ?>) item).forEach((method, operation) -> {
                    if (operation instanceof Map<?, ?> details && details.get("responses") instanceof Map<?, ?> responses) {
                        result.put(method + " " + path, responses.keySet());
                    }
                });
            }
        });
        return result;
    }
}
