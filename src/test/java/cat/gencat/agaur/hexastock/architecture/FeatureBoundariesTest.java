package cat.gencat.agaur.hexastock.architecture;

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
 *       │             │              │
 *       └─────────────┴──────────────┴──► shared
 * </pre>
 *
 * <p>Portfolio asks market data for prices through {@code GetStockPriceUseCase}.
 * Market data never depends on portfolio, and {@code shared} depends on no feature.</p>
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
    @DisplayName("Rule 9: portfolio uses market data only through its public contract")
    void rule09PortfolioUsesMarketDataContract() {
        ArchitectureRules.RULE_09_PORTFOLIO_USES_MARKETDATA_CONTRACT.check(production);
    }

    @Test
    @DisplayName("Rule 10: only portfolio application code may ask market data for prices")
    void rule10OnlyPortfolioApplicationAsksMarketData() {
        ArchitectureRules.RULE_10_ONLY_PORTFOLIO_APPLICATION_ASKS_MARKETDATA.check(production);
    }

    @Test
    @DisplayName("Rule 11: the shared kernel does not depend on any feature")
    void rule11SharedKernelDoesNotKnowFeatures() {
        ArchitectureRules.RULE_11_SHARED_KERNEL_DOES_NOT_KNOW_FEATURES.check(production);
    }

    @Test
    @DisplayName("Rule 11b: features, shared and bootstrap have no dependency cycles")
    void rule11bNoCycles() {
        ArchitectureRules.RULE_11B_FEATURES_ARE_FREE_OF_CYCLES.check(production);
    }
}
