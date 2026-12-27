package io.github.alfredorueda.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Rules 8&ndash;11b: the borders between features.
 *
 * <pre>
 *   bootstrap ──► portfolio ──► marketdata (only application.port.in + domain)
 *       │   └───► identity              │
 *       │             │                 │
 *       └─────────────┴─────────────────┴──► shared
 * </pre>
 *
 * <p>Portfolio asks market data for prices through {@code GetStockPriceUseCase} and
 * {@code GetClosingPricesUseCase}. Market data never depends on portfolio, identity is
 * used only by {@code bootstrap}, and {@code shared} depends on no feature.
 * Rules 9 and 10 apply to every feature, including new ones.</p>
 */
@Tag("fast")
@Tag("architecture")
@DisplayName("Borders between features")
class FeatureBoundariesTest {

    private static JavaClasses production;

    @BeforeAll
    static void importProductionClasses() {
        production = ArchitectureRules.productionClasses();
    }

    @Test
    @DisplayName("Rule 8: market data does not depend on portfolio")
    void rule08MarketDataDoesNotKnowPortfolio() {
        ArchitectureRules.RULE_08_MARKETDATA_DOES_NOT_KNOW_PORTFOLIO.check(production);
    }

    @Test
    @DisplayName("Rule 9: a feature uses another feature only through its public contract")
    void rule09FeaturesMeetThroughPublicContracts() {
        ArchitectureRules.RULE_09_FEATURES_MEET_THROUGH_PUBLIC_CONTRACTS.check(production);
    }

    @Test
    @DisplayName("Rule 10: inside a feature, only the application layer uses other features")
    void rule10OnlyApplicationCodeUsesOtherFeatures() {
        ArchitectureRules.RULE_10_ONLY_APPLICATION_CODE_USES_OTHER_FEATURES.check(production);
    }

    @Test
    @DisplayName("Rule 11: the shared kernel does not depend on any feature or on bootstrap")
    void rule11SharedKernelDoesNotKnowFeatures() {
        ArchitectureRules.RULE_11_SHARED_KERNEL_DOES_NOT_KNOW_FEATURES.check(production);
    }

    @Test
    @DisplayName("Rule 11b: features, shared and bootstrap have no dependency cycles")
    void rule11bNoCycles() {
        ArchitectureRules.RULE_11B_FEATURES_ARE_FREE_OF_CYCLES.check(production);
    }
}
