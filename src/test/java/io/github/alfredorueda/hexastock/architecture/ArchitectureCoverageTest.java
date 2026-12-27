package io.github.alfredorueda.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Rule 12 and a safety net for the other rules.
 *
 * <p>If a package is renamed, a rule such as "classes in {@code ..domain..}
 * must ..." could suddenly select no classes and pass without checking
 * anything. These tests fail instead: every expected layer must still contain
 * classes, and every class must live in a known package.</p>
 */
@Tag("fast")
@Tag("architecture")
@DisplayName("Architecture coverage")
class ArchitectureCoverageTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = ArchitectureRules.productionClasses();
    }

    @Test
    @DisplayName("Rule 12: every production class lives in a known feature layer, shared or bootstrap")
    void everyClassHasAKnownPlace() {
        ArchitectureRules.RULE_12_EVERY_CLASS_HAS_A_KNOWN_PLACE.check(production);
    }

    @ParameterizedTest(name = "{0} contains classes")
    @ValueSource(strings = {
            "portfolio.domain",
            "portfolio.application.port.in",
            "portfolio.application.port.out",
            "portfolio.application.service",
            "portfolio.adapter.in.web",
            "portfolio.adapter.out.persistence.jpa",
            "portfolio.adapter.out.persistence.mongodb",
            "identity.domain",
            "identity.application.port.in",
            "identity.application.port.out",
            "identity.application.service",
            "identity.adapter.in.web",
            "identity.adapter.out.security",
            "identity.adapter.out.persistence.jpa",
            "identity.adapter.out.persistence.mongodb",
            "marketdata.domain",
            "marketdata.application.port.in",
            "marketdata.application.port.out",
            "marketdata.application.service",
            "marketdata.adapter.in.web",
            "marketdata.adapter.out.provider",
            "shared.domain",
            "bootstrap"
    })
    @DisplayName("Each expected layer still contains classes")
    void expectedLayerIsNotEmpty(String relativePackage) {
        String pkg = ArchitectureRules.ROOT + "." + relativePackage;
        boolean found = production.stream().anyMatch(c -> c.getPackageName().startsWith(pkg));
        assertTrue(found, "No production classes found in " + pkg
                + ". Was the package renamed? Update ArchitectureRules on purpose.");
    }
}
