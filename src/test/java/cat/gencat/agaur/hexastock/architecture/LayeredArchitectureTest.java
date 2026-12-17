package cat.gencat.agaur.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Rules 1&ndash;5: inside every feature, dependencies go down.
 *
 * <pre>
 *   web  ──►  application  ──►  persistence (provider in marketdata)
 *    │             │                 │
 *    └─────────────┴──────►  domain ◄┘
 * </pre>
 *
 * <p>The rules are defined in {@link ArchitectureRules}. Only production classes
 * are checked; the deliberately broken examples used by
 * {@link ArchitectureRulesCatchViolationsTest} live in the test tree and are not imported.</p>
 */
@Tag("fast")
@Tag("architecture")
@DisplayName("Layer rules inside each feature")
class LayeredArchitectureTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = ArchitectureRules.productionClasses();
    }

    @Test
    @DisplayName("Rule 1: nothing depends on the web layer")
    void rule01NothingDependsOnWeb() {
        ArchitectureRules.RULE_01_NOTHING_DEPENDS_ON_WEB.check(production);
    }

    @Test
    @DisplayName("Rule 2: the web layer calls services, never repositories or price providers")
    void rule02WebGoesThroughServices() {
        ArchitectureRules.RULE_02_WEB_GOES_THROUGH_SERVICES.check(production);
    }

    @Test
    @DisplayName("Rule 3: repositories and price providers do not call services")
    void rule03PersistenceDoesNotCallServices() {
        ArchitectureRules.RULE_03_PERSISTENCE_DOES_NOT_CALL_SERVICES.check(production);
    }

    @Test
    @DisplayName("Rule 4: the domain does not depend on any other layer")
    void rule04DomainDoesNotKnowOtherLayers() {
        ArchitectureRules.RULE_04_DOMAIN_DOES_NOT_KNOW_OTHER_LAYERS.check(production);
    }

    @Test
    @DisplayName("Rule 5: the domain uses only Java and the JPA mapping annotations")
    void rule05DomainUsesOnlyJavaAndJpa() {
        ArchitectureRules.RULE_05_DOMAIN_USES_ONLY_JAVA_AND_JPA.check(production);
    }
}
