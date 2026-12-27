package io.github.alfredorueda.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Rules 11&ndash;15: the borders between features.
 *
 * <pre>
 *   portfolio ──► marketdata (only application + domain)
 *       │              │
 *       └──────────────┴──► shared
 * </pre>
 *
 * <p>Portfolio asks market data for prices through {@code StockPriceService}.
 * Market data never depends on portfolio, and {@code shared} depends on no feature.
 * Rules 12, 13 and 15 apply to every feature, including new ones.</p>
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
    @DisplayName("Rule 11: market data does not depend on portfolio")
    void rule11MarketDataDoesNotKnowPortfolio() {
        ArchitectureRules.RULE_11_MARKETDATA_DOES_NOT_KNOW_PORTFOLIO.check(production);
    }

    @Test
    @DisplayName("Rule 12: a feature uses another feature only through its application and domain packages")
    void rule12FeaturesMeetThroughApplicationAndDomain() {
        ArchitectureRules.RULE_12_FEATURES_MEET_THROUGH_APPLICATION_AND_DOMAIN.check(production);
    }

    @Test
    @DisplayName("Rule 13: inside a feature, only the application layer uses other features")
    void rule13OnlyServicesUseOtherFeatures() {
        ArchitectureRules.RULE_13_ONLY_SERVICES_USE_OTHER_FEATURES.check(production);
    }

    @Test
    @DisplayName("Rule 14: shared does not depend on any feature or on configuration")
    void rule14SharedDoesNotKnowFeatures() {
        ArchitectureRules.RULE_14_SHARED_DOES_NOT_KNOW_FEATURES.check(production);
    }

    @Test
    @DisplayName("Rule 15: features, shared and configuration have no dependency cycles")
    void rule15NoCycles() {
        ArchitectureRules.RULE_15_FEATURES_ARE_FREE_OF_CYCLES.check(production);
    }
}
