package io.github.alfredorueda.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Rules 1&ndash;7 (and 6b): inside every feature, dependencies point inwards.
 * Rule 13: inside the Portfolio aggregate, only the persistence adapters rebuild a stored portfolio.
 * Rule 14: every portfolio use case takes the signed-in user first.
 *
 * <pre>
 *   adapter.in ──► application.port.in ◄── application.service ──► application.port.out ◄── adapter.out
 *                                                  │
 *                                                  ▼
 *                                               domain
 * </pre>
 *
 * <p>The rules are defined in {@link ArchitectureRules}. Only production classes
 * are checked; the deliberately broken examples used by
 * {@link ArchitectureRulesCatchViolationsTest} live in the test tree and are not imported.</p>
 */
@Tag("fast")
@Tag("architecture")
@DisplayName("Hexagonal rules inside each feature, and the Portfolio aggregate")
class HexagonalArchitectureTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = ArchitectureRules.productionClasses();
    }

    @Test
    @DisplayName("Rule 1: the domain is plain Java")
    void rule01DomainIsPlainJava() {
        ArchitectureRules.RULE_01_DOMAIN_IS_PLAIN_JAVA.check(production);
    }

    @Test
    @DisplayName("Rule 2: the domain does not know the application, the adapters or bootstrap")
    void rule02DomainDoesNotKnowOuterLayers() {
        ArchitectureRules.RULE_02_DOMAIN_DOES_NOT_KNOW_OUTER_LAYERS.check(production);
    }

    @Test
    @DisplayName("Rule 3: the application layer uses no framework except @Transactional")
    void rule03ApplicationUsesNoFramework() {
        ArchitectureRules.RULE_03_APPLICATION_USES_NO_FRAMEWORK.check(production);
    }

    @Test
    @DisplayName("Rule 4: the application layer does not know adapters or bootstrap")
    void rule04ApplicationDoesNotKnowAdapters() {
        ArchitectureRules.RULE_04_APPLICATION_DOES_NOT_KNOW_ADAPTERS.check(production);
    }

    @Test
    @DisplayName("Rule 5: inbound adapters call use cases, never services or persistence")
    void rule05InboundAdaptersCallUseCases() {
        ArchitectureRules.RULE_05_INBOUND_ADAPTERS_CALL_USE_CASES.check(production);
    }

    @Test
    @DisplayName("Rule 6: outbound adapters only implement ports")
    void rule06OutboundAdaptersDoNotCallInwards() {
        ArchitectureRules.RULE_06_OUTBOUND_ADAPTERS_DO_NOT_CALL_INWARDS.check(production);
    }

    @Test
    @DisplayName("Rule 6b: outbound adapters (for example JPA and MongoDB) do not depend on each other")
    void rule06bOutboundAdaptersAreIndependent() {
        ArchitectureRules.RULE_06B_OUTBOUND_ADAPTERS_ARE_INDEPENDENT.check(production);
    }

    @Test
    @DisplayName("Rule 7: nothing depends on bootstrap")
    void rule07NothingDependsOnBootstrap() {
        ArchitectureRules.RULE_07_ONLY_BOOTSTRAP_WIRES.check(production);
    }

    @Test
    @DisplayName("Rule 13: only the persistence adapters rebuild a stored portfolio")
    void rule13OnlyPersistenceRebuildsAPortfolio() {
        ArchitectureRules.RULE_13_ONLY_PERSISTENCE_REBUILDS_A_PORTFOLIO.check(production);
    }

    @Test
    @DisplayName("Rule 14: every portfolio use case takes the signed-in user first")
    void rule14PortfolioUseCasesAskWhoIsCalling() {
        ArchitectureRules.RULE_14_PORTFOLIO_USE_CASES_ASK_WHO_IS_CALLING.check(production);
    }
}
