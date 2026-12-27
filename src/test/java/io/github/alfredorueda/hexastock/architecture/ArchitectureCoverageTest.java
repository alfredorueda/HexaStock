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
 * Rule 16 and a safety net for the other rules.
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
    @DisplayName("Rule 16: every production class lives in a known feature layer, shared or configuration")
    void everyClassHasAKnownPlace() {
        ArchitectureRules.RULE_16_EVERY_CLASS_HAS_A_KNOWN_PLACE.check(production);
    }

    @ParameterizedTest(name = "{0} contains classes")
    @ValueSource(strings = {
            "portfolio.web",
            "portfolio.application",
            "portfolio.domain",
            "portfolio.persistence",
            "marketdata.web",
            "marketdata.application",
            "marketdata.domain",
            "marketdata.infrastructure",
            "shared.domain",
            "shared.application",
            "shared.persistence",
            "shared.web",
            "configuration"
    })
    @DisplayName("Each expected layer still contains classes")
    void expectedLayerIsNotEmpty(String relativePackage) {
        String pkg = ArchitectureRules.ROOT + "." + relativePackage;
        boolean found = production.stream().anyMatch(c -> c.getPackageName().startsWith(pkg));
        assertTrue(found, "No production classes found in " + pkg
                + ". Was the package renamed? Update ArchitectureRules on purpose.");
    }
}
