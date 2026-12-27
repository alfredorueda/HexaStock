package io.github.alfredorueda.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves that the architecture rules really fail the build.
 *
 * <p>The package {@code architecture.forbidden} contains small classes that break
 * the rules on purpose (and one that follows them, for contrast). Each test runs one
 * real rule against them and expects a violation that names the offending class.
 * It is one concrete example, not a proof that every part of the rule is right. The rules
 * with a test are 1, 3, 5, 6b, 8, 9, 10, 11, 13 and 14.</p>
 *
 * <p>Why this matters: all features share one classpath, so the forbidden
 * imports below compile without errors. Only these checks stop them.</p>
 */
@Tag("fast")
@Tag("architecture")
@DisplayName("Architecture rules catch forbidden dependencies")
class ArchitectureRulesCatchViolationsTest {

    private static JavaClasses forbidden;

    @BeforeAll
    static void importForbiddenExamples() {
        forbidden = new ClassFileImporter()
                .importPackages(ArchitectureRules.ROOT + ".architecture.forbidden");
    }

    @Test
    @DisplayName("Rule 1 rejects a domain class that uses Spring")
    void rule01RejectsSpringInTheDomain() {
        assertViolation(ArchitectureRules.RULE_01_DOMAIN_IS_PLAIN_JAVA, "PortfolioThatUsesSpring.context");
    }

    @Test
    @DisplayName("Rule 1 rejects a domain class that uses Spring Data (a library package called 'domain')")
    void rule01RejectsSpringDataInTheDomain() {
        assertViolation(ArchitectureRules.RULE_01_DOMAIN_IS_PLAIN_JAVA, "PortfolioThatUsesSpringData");
    }

    @Test
    @DisplayName("Rule 3 rejects an outbound port that returns Spring Data types")
    void rule03RejectsSpringDataInAPort() {
        assertViolation(ArchitectureRules.RULE_03_APPLICATION_USES_NO_FRAMEWORK, "PagedHistoryPort");
    }

    @Test
    @DisplayName("Rule 5 rejects a controller that reads the database")
    void rule05RejectsControllerUsingPersistence() {
        assertViolation(ArchitectureRules.RULE_05_INBOUND_ADAPTERS_CALL_USE_CASES, "ControllerThatReadsTheDatabase");
    }

    @Test
    @DisplayName("Rule 6b rejects a JPA adapter that uses the MongoDB adapter")
    void rule06bRejectsOutboundAdapterUsingAnother() {
        assertViolation(ArchitectureRules.RULE_06B_OUTBOUND_ADAPTERS_ARE_INDEPENDENT, "JpaAdapterThatReadsMongo");
    }

    @Test
    @DisplayName("Rule 6b rejects a persistence adapter that uses a security adapter")
    void rule06bRejectsPersistenceUsingSecurity() {
        assertViolation(ArchitectureRules.RULE_06B_OUTBOUND_ADAPTERS_ARE_INDEPENDENT, "UserTableThatHashesPasswords");
    }

    @Test
    @DisplayName("Rule 8 rejects market data code that knows portfolios")
    void rule08RejectsMarketDataDependingOnPortfolio() {
        assertViolation(ArchitectureRules.RULE_08_MARKETDATA_DOES_NOT_KNOW_PORTFOLIO, "QuoteServiceThatKnowsPortfolios");
    }

    @Test
    @DisplayName("Rule 9 rejects portfolio code that calls a market-data adapter")
    void rule09RejectsPortfolioBypassingTheContract() {
        assertViolation(ArchitectureRules.RULE_09_FEATURES_MEET_THROUGH_PUBLIC_CONTRACTS, "SellServiceThatCallsTheProvider");
    }

    @Test
    @DisplayName("Rule 9 also protects a brand-new feature")
    void rule09CoversNewFeatures() {
        assertViolation(ArchitectureRules.RULE_09_FEATURES_MEET_THROUGH_PUBLIC_CONTRACTS,
                "WatchlistServiceThatCallsQuoteInternals");
    }

    @Test
    @DisplayName("Rule 9 accepts application code that uses another feature's use case")
    void rule09AcceptsThePublicContract() {
        String report = report(ArchitectureRules.RULE_09_FEATURES_MEET_THROUGH_PUBLIC_CONTRACTS);
        assertFalse(report.contains("SellServiceThatUsesTheContract"),
                "The public contract must be allowed, but the report was:\n" + report);
    }

    @Test
    @DisplayName("Rule 10 rejects a domain class that uses another feature")
    void rule10RejectsDomainUsingAnotherFeature() {
        assertViolation(ArchitectureRules.RULE_10_ONLY_APPLICATION_CODE_USES_OTHER_FEATURES, "HoldingThatFetchesQuotes");
    }

    @Test
    @DisplayName("Rule 10 rejects an adapter that uses another feature")
    void rule10RejectsAdapterUsingAnotherFeature() {
        assertViolation(ArchitectureRules.RULE_10_ONLY_APPLICATION_CODE_USES_OTHER_FEATURES, "ControllerThatUsesQuoteUseCase");
    }

    @Test
    @DisplayName("Rules 9 and 10 do not mistake Spring Data for another feature")
    void rules09And10IgnoreLibraryPackages() {
        for (ArchRule rule : new ArchRule[] {
                ArchitectureRules.RULE_09_FEATURES_MEET_THROUGH_PUBLIC_CONTRACTS,
                ArchitectureRules.RULE_10_ONLY_APPLICATION_CODE_USES_OTHER_FEATURES}) {
            String report = report(rule);
            assertFalse(report.contains("SortedPortfolioQuery"),
                    "An adapter may use Spring Data, but the report was:\n" + report);
        }
    }

    @Test
    @DisplayName("Rule 11 rejects a shared class that knows a feature")
    void rule11RejectsSharedKernelDependingOnFeature() {
        assertViolation(ArchitectureRules.RULE_11_SHARED_KERNEL_DOES_NOT_KNOW_FEATURES, "MoneyThatKnowsPortfolios");
    }

    @Test
    @DisplayName("Rule 11 rejects a shared class that knows bootstrap")
    void rule11RejectsSharedKernelDependingOnBootstrap() {
        assertViolation(ArchitectureRules.RULE_11_SHARED_KERNEL_DOES_NOT_KNOW_FEATURES, "SharedServiceThatKnowsBootstrap");
    }

    @Test
    @DisplayName("Rule 13 rejects a service that adds stored shares to a holding")
    void rule13RejectsAServiceThatRebuildsAPortfolio() {
        assertViolation(ArchitectureRules.RULE_13_ONLY_PERSISTENCE_REBUILDS_A_PORTFOLIO, "ServiceThatAddsSharesWithoutPaying");
    }

    @Test
    @DisplayName("Rule 13 rejects a rebuild through a method reference too")
    void rule13RejectsAMethodReference() {
        assertViolation(ArchitectureRules.RULE_13_ONLY_PERSISTENCE_REBUILDS_A_PORTFOLIO, "ServiceThatCopiesHoldings");
    }

    @Test
    @DisplayName("Rule 13 lets a persistence mapper rebuild a portfolio")
    void rule13AcceptsAPersistenceMapper() {
        String report = report(ArchitectureRules.RULE_13_ONLY_PERSISTENCE_REBUILDS_A_PORTFOLIO);
        assertFalse(report.contains("MapperThatRebuildsAPortfolio"),
                "A persistence adapter may rebuild a portfolio, but the report was:\n" + report);
    }

    @Test
    @DisplayName("Rule 14 rejects a portfolio use case that does not ask who is calling")
    void rule14RejectsAUseCaseWithoutAUser() {
        assertViolation(ArchitectureRules.RULE_14_PORTFOLIO_USE_CASES_ASK_WHO_IS_CALLING,
                "UseCaseThatForgetsTheUser.close(");
    }

    @Test
    @DisplayName("Rule 14 accepts a portfolio use case that takes the user first")
    void rule14AcceptsAUseCaseWithAUser() {
        String report = report(ArchitectureRules.RULE_14_PORTFOLIO_USE_CASES_ASK_WHO_IS_CALLING);
        assertFalse(report.contains("UseCaseThatForgetsTheUser.open("),
                "A use case that takes the user first is right, but the report was:\n" + report);
    }

    @Test
    @DisplayName("Rule 14 accepts the input record of a use case")
    void rule14AcceptsTheInputOfAUseCase() {
        String report = report(ArchitectureRules.RULE_14_PORTFOLIO_USE_CASES_ASK_WHO_IS_CALLING);
        assertFalse(report.contains("InputOfAUseCase"),
                "The methods of an input record are not use cases, but the report was:\n" + report);
    }

    private static void assertViolation(ArchRule rule, String offendingClass) {
        EvaluationResult result = rule.evaluate(forbidden);
        assertTrue(result.hasViolation(), "Expected a violation of: " + rule.getDescription());
        String report = report(rule);
        assertTrue(report.contains(offendingClass),
                "Expected the report to name " + offendingClass + " but it was:\n" + report);
    }

    private static String report(ArchRule rule) {
        return String.join("\n", rule.evaluate(forbidden).getFailureReport().getDetails());
    }
}
