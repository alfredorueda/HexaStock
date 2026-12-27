package io.github.alfredorueda.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Rules 6&ndash;10: each framework stays in the layer that needs it.
 *
 * <ul>
 *   <li>Spring Web, HTTP and the servlet API: {@code web}, plus the HTTP client of the
 *       price providers in {@code infrastructure}.</li>
 *   <li>Calls to external HTTP services: {@code infrastructure} only.</li>
 *   <li>JPA: {@code domain} (the entity mapping) and {@code persistence}.</li>
 *   <li>Spring Data: {@code persistence}.</li>
 *   <li>Cache and retry setup: {@code configuration}, which nobody calls.</li>
 * </ul>
 */
@Tag("fast")
@Tag("architecture")
@DisplayName("Where each framework may be used")
class FrameworkUsageTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = ArchitectureRules.productionClasses();
    }

    @Test
    @DisplayName("Rule 6: Spring Web, HTTP and the servlet API are used only in the web layer and in infrastructure")
    void rule06SpringWebOnlyInWebAndInfrastructure() {
        ArchitectureRules.RULE_06_SPRING_WEB_ONLY_IN_WEB_AND_INFRASTRUCTURE.check(production);
    }

    @Test
    @DisplayName("Rule 7: only infrastructure calls external HTTP services")
    void rule07OnlyInfrastructureCallsHttpServices() {
        ArchitectureRules.RULE_07_ONLY_INFRASTRUCTURE_CALLS_HTTP_SERVICES.check(production);
    }

    @Test
    @DisplayName("Rule 8: only the domain and the persistence layer use JPA")
    void rule08JpaOnlyInDomainAndPersistence() {
        ArchitectureRules.RULE_08_JPA_ONLY_IN_DOMAIN_AND_PERSISTENCE.check(production);
    }

    @Test
    @DisplayName("Rule 9: only the persistence layer uses Spring Data")
    void rule09SpringDataOnlyInPersistence() {
        ArchitectureRules.RULE_09_SPRING_DATA_ONLY_IN_PERSISTENCE.check(production);
    }

    @Test
    @DisplayName("Rule 10: nothing depends on configuration")
    void rule10NothingDependsOnConfiguration() {
        ArchitectureRules.RULE_10_NOTHING_DEPENDS_ON_CONFIGURATION.check(production);
    }
}
