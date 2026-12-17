package cat.gencat.agaur.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Rules 10&ndash;14: the borders between features.
 *
 * <pre>
 *   portfolio ──► marketdata (only application + domain)
 *       │              │
 *       └──────────────┴──► shared
 * </pre>
 *
 * <p>Portfolio asks market data for prices through {@code StockPriceService}.
 * Market data never depends on portfolio, and {@code shared} depends on no feature.
 * Rules 11, 12 and 14 apply to every feature, including new ones.</p>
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
    @DisplayName("Rule 10: market data does not depend on portfolio")
    void rule10MarketDataDoesNotKnowPortfolio() {
        ArchitectureRules.RULE_10_MARKETDATA_DOES_NOT_KNOW_PORTFOLIO.check(production);
    }

    @Test
    @DisplayName("Rule 11: a feature uses another feature only through its application and domain packages")
    void rule11FeaturesMeetThroughApplicationAndDomain() {
        ArchitectureRules.RULE_11_FEATURES_MEET_THROUGH_APPLICATION_AND_DOMAIN.check(production);
    }

    @Test
    @DisplayName("Rule 12: inside a feature, only the application layer uses other features")
    void rule12OnlyServicesUseOtherFeatures() {
        ArchitectureRules.RULE_12_ONLY_SERVICES_USE_OTHER_FEATURES.check(production);
    }

    @Test
    @DisplayName("Rule 13: shared does not depend on any feature or on configuration")
    void rule13SharedDoesNotKnowFeatures() {
        ArchitectureRules.RULE_13_SHARED_DOES_NOT_KNOW_FEATURES.check(production);
    }

    @Test
    @DisplayName("Rule 14: features, shared and configuration have no dependency cycles")
    void rule14NoCycles() {
        ArchitectureRules.RULE_14_FEATURES_ARE_FREE_OF_CYCLES.check(production);
    }
}
