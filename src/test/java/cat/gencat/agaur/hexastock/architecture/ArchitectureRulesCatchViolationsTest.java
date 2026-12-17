package cat.gencat.agaur.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Proves that the architecture rules really fail the build.
 *
 * <p>The package {@code architecture.forbidden} contains small classes that break
 * the rules on purpose (and a few that follow them, for contrast). Each test runs one
 * real rule against them and expects a violation that names the offending class.
 * If someone weakens a rule by mistake, the matching test here turns red.</p>
 *
 * <p>Why this matters: all features share one classpath, so the forbidden
 * imports compile without errors. Only these checks stop them.</p>
 */
@Tag("fast")
@Tag("architecture")
@DisplayName("Architecture rules catch forbidden dependencies")
class ArchitectureRulesCatchViolationsTest {

    private static final String FORBIDDEN_PACKAGE = ArchitectureRules.ROOT + ".architecture.forbidden";

    private static JavaClasses forbidden;

    @BeforeAll
    static void importForbiddenExamples() {
        forbidden = new ClassFileImporter().importPackages(FORBIDDEN_PACKAGE);
    }

    @Nested
    @DisplayName("Layers")
    class Layers {

        @Test
        @DisplayName("Rule 1 rejects a service that depends on a web request")
        void rule01RejectsAServiceThatKnowsTheWeb() {
            assertViolation(ArchitectureRules.RULE_01_NOTHING_DEPENDS_ON_WEB, "ServiceThatReadsAWebRequest");
        }

        @Test
        @DisplayName("Rule 2 rejects a controller that reads the database")
        void rule02RejectsAControllerThatUsesARepository() {
            assertViolation(ArchitectureRules.RULE_02_WEB_GOES_THROUGH_SERVICES, "ControllerThatReadsTheDatabase");
        }

        @Test
        @DisplayName("Rule 3 rejects a repository that calls a service")
        void rule03RejectsARepositoryThatCallsAService() {
            assertViolation(ArchitectureRules.RULE_03_PERSISTENCE_DOES_NOT_CALL_SERVICES, "RepositoryThatCallsAService");
        }

        @Test
        @DisplayName("Rule 4 rejects an entity that saves itself through a repository")
        void rule04RejectsADomainClassThatUsesARepository() {
            assertViolation(ArchitectureRules.RULE_04_DOMAIN_DOES_NOT_KNOW_OTHER_LAYERS, "PortfolioThatSavesItself");
        }

        @Test
        @DisplayName("Rule 5 rejects a domain class that uses Spring")
        void rule05RejectsSpringInTheDomain() {
            assertViolation(ArchitectureRules.RULE_05_DOMAIN_USES_ONLY_JAVA_AND_JPA, "PortfolioThatUsesSpring");
        }

        @Test
        @DisplayName("Rule 5 rejects a domain class that uses Spring Data (a library package called 'domain')")
        void rule05RejectsSpringDataInTheDomain() {
            assertViolation(ArchitectureRules.RULE_05_DOMAIN_USES_ONLY_JAVA_AND_JPA, "PortfolioThatUsesSpringData");
        }

        @Test
        @DisplayName("Rule 5 accepts JPA mapping annotations in the domain")
        void rule05AcceptsJpaAnnotationsInTheDomain() {
            assertNoViolationFor(ArchitectureRules.RULE_05_DOMAIN_USES_ONLY_JAVA_AND_JPA, "LotWithAColumnMapping");
        }
    }

    @Nested
    @DisplayName("Frameworks")
    class Frameworks {

        @Test
        @DisplayName("Rule 6 rejects a service that builds HTTP responses")
        void rule06RejectsHttpResponsesInAService() {
            assertViolation(ArchitectureRules.RULE_06_SPRING_WEB_ONLY_IN_WEB_AND_INFRASTRUCTURE,
                    "ServiceThatAnswersHttp");
        }

        @Test
        @DisplayName("Rule 6 rejects an application exception that extends ResponseStatusException")
        void rule06RejectsAnExceptionThatCarriesAnHttpStatus() {
            assertViolation(ArchitectureRules.RULE_06_SPRING_WEB_ONLY_IN_WEB_AND_INFRASTRUCTURE,
                    "ExceptionThatCarriesAnHttpStatus");
        }

        @Test
        @DisplayName("Rule 6 rejects a service that reads the current HTTP request")
        void rule06RejectsAServiceThatReadsTheCurrentRequest() {
            assertViolation(ArchitectureRules.RULE_06_SPRING_WEB_ONLY_IN_WEB_AND_INFRASTRUCTURE,
                    "ServiceThatReadsTheCurrentRequest");
        }

        @Test
        @DisplayName("Rule 7 rejects a service that uses the EntityManager")
        void rule07RejectsJpaInAService() {
            assertViolation(ArchitectureRules.RULE_07_JPA_ONLY_IN_DOMAIN_AND_PERSISTENCE, "ServiceThatUsesTheEntityManager");
        }

        @Test
        @DisplayName("Rule 7 rejects a controller that chooses the database lock")
        void rule07RejectsJpaInAController() {
            assertViolation(ArchitectureRules.RULE_07_JPA_ONLY_IN_DOMAIN_AND_PERSISTENCE, "ControllerThatLocksTheRow");
        }

        @Test
        @DisplayName("Rule 7 accepts JPA mapping annotations in the domain")
        void rule07AcceptsJpaAnnotationsInTheDomain() {
            assertNoViolationFor(ArchitectureRules.RULE_07_JPA_ONLY_IN_DOMAIN_AND_PERSISTENCE, "LotWithAColumnMapping");
        }

        @Test
        @DisplayName("Rule 8 rejects a service whose method uses Spring Data paging")
        void rule08RejectsSpringDataInAService() {
            assertViolation(ArchitectureRules.RULE_08_SPRING_DATA_ONLY_IN_PERSISTENCE, "ServiceThatPagesTheHistory");
        }

        @Test
        @DisplayName("Rule 8 rejects a domain class that extends a Spring Data class")
        void rule08RejectsSpringDataInTheDomain() {
            assertViolation(ArchitectureRules.RULE_08_SPRING_DATA_ONLY_IN_PERSISTENCE, "PortfolioThatUsesSpringData");
        }

        @Test
        @DisplayName("Rule 8 accepts Spring Data in the persistence layer")
        void rule08AcceptsSpringDataInPersistence() {
            assertNoViolationFor(ArchitectureRules.RULE_08_SPRING_DATA_ONLY_IN_PERSISTENCE, "SortedPortfolioQuery");
        }

        @Test
        @DisplayName("Rule 9 rejects a class that depends on configuration")
        void rule09RejectsADependencyOnConfiguration() {
            assertViolation(ArchitectureRules.RULE_09_NOTHING_DEPENDS_ON_CONFIGURATION, "SharedServiceThatKnowsConfiguration");
        }
    }

    @Nested
    @DisplayName("Features")
    class Features {

        @Test
        @DisplayName("Rule 10 rejects market data code that knows portfolios")
        void rule10RejectsMarketDataDependingOnPortfolio() {
            assertViolation(ArchitectureRules.RULE_10_MARKETDATA_DOES_NOT_KNOW_PORTFOLIO, "QuoteServiceThatKnowsPortfolios");
        }

        @Test
        @DisplayName("Rule 11 rejects portfolio code that calls a market-data provider")
        void rule11RejectsPortfolioBypassingTheService() {
            assertViolation(ArchitectureRules.RULE_11_FEATURES_MEET_THROUGH_APPLICATION_AND_DOMAIN,
                    "SellServiceThatCallsTheProvider");
        }

        @Test
        @DisplayName("Rule 11 also protects a brand-new feature")
        void rule11CoversNewFeatures() {
            assertViolation(ArchitectureRules.RULE_11_FEATURES_MEET_THROUGH_APPLICATION_AND_DOMAIN,
                    "WatchlistServiceThatCallsTheQuoteProvider");
        }

        @Test
        @DisplayName("Rule 11 accepts a service that uses another feature's service and domain")
        void rule11AcceptsApplicationAndDomain() {
            assertNoViolationFor(ArchitectureRules.RULE_11_FEATURES_MEET_THROUGH_APPLICATION_AND_DOMAIN,
                    "SellServiceThatUsesTheQuoteService");
        }

        @Test
        @DisplayName("Rule 12 rejects an entity that uses another feature")
        void rule12RejectsDomainUsingAnotherFeature() {
            assertViolation(ArchitectureRules.RULE_12_ONLY_SERVICES_USE_OTHER_FEATURES, "HoldingThatKnowsQuotes");
        }

        @Test
        @DisplayName("Rule 12 rejects a controller that uses another feature")
        void rule12RejectsWebUsingAnotherFeature() {
            assertViolation(ArchitectureRules.RULE_12_ONLY_SERVICES_USE_OTHER_FEATURES, "ControllerThatUsesTheQuoteService");
        }

        @Test
        @DisplayName("Rules 11 and 12 do not mistake Spring Data for another feature")
        void rules11And12IgnoreLibraryPackages() {
            assertNoViolationFor(ArchitectureRules.RULE_11_FEATURES_MEET_THROUGH_APPLICATION_AND_DOMAIN,
                    "SortedPortfolioQuery");
            assertNoViolationFor(ArchitectureRules.RULE_12_ONLY_SERVICES_USE_OTHER_FEATURES, "SortedPortfolioQuery");
        }

        @Test
        @DisplayName("Rule 13 rejects shared code that knows a feature")
        void rule13RejectsSharedDependingOnAFeature() {
            assertViolation(ArchitectureRules.RULE_13_SHARED_DOES_NOT_KNOW_FEATURES, "MoneyThatKnowsPortfolios");
        }

        @Test
        @DisplayName("Rule 13 rejects shared code that knows configuration")
        void rule13RejectsSharedDependingOnConfiguration() {
            assertViolation(ArchitectureRules.RULE_13_SHARED_DOES_NOT_KNOW_FEATURES, "SharedServiceThatKnowsConfiguration");
        }

        @Test
        @DisplayName("Rule 14 rejects two features that depend on each other")
        void rule14RejectsACycleBetweenFeatures() {
            // portfolio -> marketdata: SellServiceThatUsesTheQuoteService (allowed on its own)
            // marketdata -> portfolio: QuoteServiceThatKnowsPortfolios (closes the cycle)
            assertViolation(ArchitectureRules.RULE_14_FEATURES_ARE_FREE_OF_CYCLES, "QuoteServiceThatKnowsPortfolios");
        }
    }

    @Nested
    @DisplayName("Coverage")
    class Coverage {

        private final ArchRule rule15 = ArchitectureRules.everyClassHasAKnownPlaceUnder(FORBIDDEN_PACKAGE);

        @Test
        @DisplayName("Rule 15 rejects a class in a package that no rule knows")
        void rule15RejectsAnUnknownPackage() {
            assertViolation(rule15, "PortfolioServiceInTheWrongPackage");
        }

        @Test
        @DisplayName("Rule 15 accepts classes in the known layers")
        void rule15AcceptsTheKnownLayers() {
            assertNoViolationFor(rule15, "SellServiceThatUsesTheQuoteService");
            assertNoViolationFor(rule15, "PortfolioThatSavesItself");
        }
    }

    private static void assertViolation(ArchRule rule, String offendingClass) {
        EvaluationResult result = rule.evaluate(forbidden);
        assertTrue(result.hasViolation(), "Expected a violation of: " + rule.getDescription());
        String report = report(rule);
        assertTrue(report.contains(offendingClass),
                "Expected the report to name " + offendingClass + " but it was:\n" + report);
    }

    private static void assertNoViolationFor(ArchRule rule, String allowedClass) {
        String report = report(rule);
        assertFalse(report.contains(allowedClass),
                allowedClass + " must be allowed, but the report was:\n" + report);
    }

    private static String report(ArchRule rule) {
        return String.join("\n", rule.evaluate(forbidden).getFailureReport().getDetails());
    }
}
