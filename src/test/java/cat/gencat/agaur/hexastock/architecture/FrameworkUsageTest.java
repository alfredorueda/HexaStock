package cat.gencat.agaur.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Rules 6&ndash;9: each framework stays in the layer that needs it.
 *
 * <ul>
 *   <li>Spring MVC and HTTP responses: {@code web}.</li>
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
    @DisplayName("Rule 6: Spring MVC, HTTP responses and the servlet API are used only in the web layer")
    void rule06SpringMvcOnlyInWeb() {
        ArchitectureRules.RULE_06_SPRING_MVC_ONLY_IN_WEB.check(production);
    }

    @Test
    @DisplayName("Rule 7: only the domain and the persistence layer use JPA")
    void rule07JpaOnlyInDomainAndPersistence() {
        ArchitectureRules.RULE_07_JPA_ONLY_IN_DOMAIN_AND_PERSISTENCE.check(production);
    }

    @Test
    @DisplayName("Rule 8: only the persistence layer uses Spring Data")
    void rule08SpringDataOnlyInPersistence() {
        ArchitectureRules.RULE_08_SPRING_DATA_ONLY_IN_PERSISTENCE.check(production);
    }

    @Test
    @DisplayName("Rule 9: nothing depends on configuration")
    void rule09NothingDependsOnConfiguration() {
        ArchitectureRules.RULE_09_NOTHING_DEPENDS_ON_CONFIGURATION.check(production);
    }
}
