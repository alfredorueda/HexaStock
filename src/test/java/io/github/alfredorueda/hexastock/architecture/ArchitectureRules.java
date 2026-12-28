package io.github.alfredorueda.hexastock.architecture;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.dependencies.SliceAssignment;
import com.tngtech.archunit.library.dependencies.SliceIdentifier;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * The architecture rules of this version of HexaStock, written as executable checks.
 *
 * <p>The code is organised <strong>by feature first</strong> ({@code portfolio},
 * {@code marketdata}) and in <strong>layers inside each feature</strong>:</p>
 *
 * <pre>
 *   web  ──►  application  ──►  persistence / infrastructure
 *    │             │                 │
 *    └─────────────┴──────►  domain ◄┘
 * </pre>
 *
 * <p>Dependencies only go down. {@code infrastructure} plays the role of
 * {@code persistence} for data that does not come from our database: in
 * {@code marketdata} it holds the price providers that call Finnhub or Alpha Vantage,
 * as {@code account.infrastructure} holds the password hasher in the project of the
 * Internet Applications Laboratory course (IAL in English, LAI in Catalan). The domain
 * entities carry their own mappings, so the domain may use persistence annotations
 * and enums. Persistence operations belong in repositories. {@code shared}
 * holds what every feature uses and {@code configuration} holds the technical setup
 * (cache, retry), as in IAL.</p>
 *
 * <p>The rules use package patterns such as {@code ROOT + "..domain.."}: any
 * {@code domain} package inside HexaStock, so every feature follows the same rules.
 * The patterns start at {@link #ROOT} on purpose. Libraries have packages called
 * {@code domain} too (Spring Data's {@code Page} lives in
 * {@code org.springframework.data.domain}), and they must not count as ours.</p>
 *
 * <p>Rules 1&ndash;5 protect the layers, rules 6&ndash;10 say where each framework may
 * be used, rules 11&ndash;15 protect the borders between features and rule 16 makes
 * sure no class escapes the checks by living in an unexpected package.</p>
 *
 * <p>Important: all features share one Maven module and one classpath, so a forbidden
 * import still <em>compiles</em>. These rules run as JUnit tests and make the build
 * fail during {@code ./mvnw test}. They check compiled dependencies; they cannot see
 * reflection, strings that name classes, or compile-time constants
 * ({@code static final} primitives and strings, which javac copies into the
 * caller).</p>
 */
final class ArchitectureRules {

    static final String ROOT = "io.github.alfredorueda.hexastock";

    private ArchitectureRules() {
    }

    /** Imports the compiled production classes of HexaStock (test classes excluded). */
    static JavaClasses productionClasses() {
        return new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages(ROOT);
    }

    // ── Inside every feature: dependencies go down ──────────────────────────

    static final ArchRule RULE_01_NOTHING_DEPENDS_ON_WEB =
            noClasses().that().resideOutsideOfPackage(ROOT + "..web..")
                    .should().dependOnClassesThat().resideInAPackage(ROOT + "..web..")
                    .as("Rule 1: nothing depends on the web layer")
                    .because("the web layer is the top layer: it turns HTTP requests into service "
                            + "calls. Services, entities and repositories must not know about "
                            + "controllers, requests or responses");

    static final ArchRule RULE_02_WEB_GOES_THROUGH_SERVICES =
            noClasses().that().resideInAPackage(ROOT + "..web..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            ROOT + "..persistence..", ROOT + "..infrastructure..")
                    .as("Rule 2: the web layer calls services, never repositories or price providers")
                    .because("a controller that reads the database skips the service, and with it "
                            + "the transaction, the row lock and the transaction history");

    static final ArchRule RULE_03_PERSISTENCE_DOES_NOT_CALL_SERVICES =
            noClasses().that().resideInAnyPackage(ROOT + "..persistence..", ROOT + "..infrastructure..")
                    .should().dependOnClassesThat().resideInAPackage(ROOT + "..application..")
                    .as("Rule 3: repositories and price providers do not call services")
                    .because("dependencies go down: services use repositories, not the other way round");

    static final ArchRule RULE_04_DOMAIN_DOES_NOT_KNOW_OTHER_LAYERS =
            noClasses().that().resideInAPackage(ROOT + "..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            ROOT + "..web..", ROOT + "..application..", ROOT + "..persistence..",
                            ROOT + "..infrastructure..", ROOT + "..configuration..")
                    .as("Rule 4: the domain does not depend on any other layer")
                    .because("the entities hold the business rules; they must work the same "
                            + "whoever calls them and wherever they are stored");

    // A package check alone would also admit EntityManager and Query.
    // Mapping annotations use enum values such as CascadeType.ALL.
    private static final DescribedPredicate<JavaClass> MAPPING_TYPES =
            resideInAnyPackage("jakarta.persistence..", "org.hibernate.annotations..")
                    .and(DescribedPredicate.describe("annotations or enum values",
                            type -> type.isAnnotation() || type.isEnum()));

    static final ArchRule RULE_05_DOMAIN_USES_ONLY_JAVA_AND_JPA =
            classes().that().resideInAPackage(ROOT + "..domain..")
                    .should().onlyDependOnClassesThat(
                            resideInAnyPackage("java..", ROOT + "..domain..").or(MAPPING_TYPES))
                    .as("Rule 5: the domain uses only Java, domain types and persistence mapping metadata")
                    .because("entities describe their mapping with annotations and enums, "
                            + "while repositories handle persistence operations");

    // ── Where each framework may be used ─────────────────────────────────────

    // Whole package trees on purpose: listing a few sub-packages (web.bind, web.servlet)
    // would let ResponseStatusException (web.server) or RequestContextHolder
    // (web.context.request) slip through.
    static final ArchRule RULE_06_SPRING_WEB_ONLY_IN_WEB_AND_INFRASTRUCTURE =
            noClasses().that().resideOutsideOfPackages(
                            ROOT + "..web..", ROOT + "..infrastructure..", ROOT + "..configuration..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework.web..", "org.springframework.http..", "jakarta.servlet..")
                    .as("Rule 6: Spring Web, HTTP and the servlet API are used only in the web layer "
                            + "and in infrastructure")
                    .because("requests, responses and status codes are the controller's business: a "
                            + "service reports a problem with its own exception, never with a "
                            + "ResponseStatusException or by reading the current request. "
                            + "Infrastructure is allowed because the price providers use Spring's "
                            + "HTTP client");

    static final ArchRule RULE_07_ONLY_INFRASTRUCTURE_CALLS_HTTP_SERVICES =
            noClasses().that().resideOutsideOfPackage(ROOT + "..infrastructure..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "org.springframework.web.client..", "org.springframework.http.client..",
                            "java.net.http..")
                    .as("Rule 7: only infrastructure calls external HTTP services")
                    .because("the price providers in marketdata.infrastructure are the only classes "
                            + "that call Finnhub or Alpha Vantage. A service or a controller with its "
                            + "own HTTP client would skip StockPriceService and the quote cache");

    static final ArchRule RULE_08_JPA_ONLY_IN_DOMAIN_AND_PERSISTENCE =
            noClasses().that().resideOutsideOfPackages(ROOT + "..domain..", ROOT + "..persistence..")
                    .should().dependOnClassesThat().resideInAnyPackage("jakarta.persistence..", "org.hibernate..")
                    .as("Rule 8: only the domain and the persistence layer use JPA")
                    .because("the entities are mapped in the domain and loaded by the repositories; "
                            + "services and controllers work with the entities, not with the "
                            + "EntityManager or JPA annotations");

    static final ArchRule RULE_09_SPRING_DATA_ONLY_IN_PERSISTENCE =
            noClasses().that().resideOutsideOfPackage(ROOT + "..persistence..")
                    .should().dependOnClassesThat().resideInAPackage("org.springframework.data..")
                    .as("Rule 9: only the persistence layer uses Spring Data")
                    .because("services call the repository methods; Spring Data types such as Page, "
                            + "Pageable or Sort stay inside the persistence layer");

    static final ArchRule RULE_10_NOTHING_DEPENDS_ON_CONFIGURATION =
            noClasses().that().resideOutsideOfPackage(ROOT + "..configuration..")
                    .should().dependOnClassesThat().resideInAPackage(ROOT + "..configuration..")
                    .as("Rule 10: nothing depends on configuration")
                    .because("configuration sets up technical concerns (cache, retry) around the "
                            + "features; a feature asks for them with an annotation, it never calls "
                            + "configuration");

    // ── Between features ─────────────────────────────────────────────────────

    static final ArchRule RULE_11_MARKETDATA_DOES_NOT_KNOW_PORTFOLIO =
            noClasses().that().resideInAPackage(ROOT + "..marketdata..")
                    .should().dependOnClassesThat().resideInAPackage(ROOT + "..portfolio..")
                    .as("Rule 11: market data does not depend on portfolio")
                    .because("quotes are useful without portfolios; the dependency goes one way only");

    static final ArchRule RULE_12_FEATURES_MEET_THROUGH_APPLICATION_AND_DOMAIN =
            classes().that(belongToAFeature())
                    .should(onlyUseOtherFeaturesThroughTheirApplicationOrDomain())
                    .as("Rule 12: a feature uses another feature only through its application "
                            + "and domain packages")
                    .because("the controllers, repositories and providers of a feature are its own "
                            + "business; for example, portfolio asks for prices through "
                            + "StockPriceService, never through a provider");

    static final ArchRule RULE_13_ONLY_SERVICES_USE_OTHER_FEATURES =
            classes().that(belongToAFeature())
                    .and(resideInAnyPackage(ROOT + "..web..", ROOT + "..domain..",
                            ROOT + "..persistence..", ROOT + "..infrastructure.."))
                    .should(notDependOnOtherFeatures())
                    .as("Rule 13: inside a feature, only the application layer uses other features")
                    .because("services are the place that coordinates features; entities work with "
                            + "their own values and controllers call their own services");

    static final ArchRule RULE_14_SHARED_DOES_NOT_KNOW_FEATURES =
            classes().that().resideInAPackage(ROOT + "..shared..")
                    .should(notDependOnOtherFeatures())
                    .andShould().onlyDependOnClassesThat(DescribedPredicate.not(resideInAPackage(ROOT + "..configuration..")))
                    .as("Rule 14: shared does not depend on any feature or on configuration")
                    .because("shared code is used by every feature, so it must not point back to one of them");

    static final ArchRule RULE_15_FEATURES_ARE_FREE_OF_CYCLES =
            slices().assignedFrom(featuresSharedAndConfiguration())
                    .should().beFreeOfCycles()
                    .as("Rule 15: features, shared and configuration have no dependency cycles")
                    .because("if two features need each other, neither can be understood, tested "
                            + "or changed on its own");

    // ── Coverage: no class hides from the rules ──────────────────────────────

    static final ArchRule RULE_16_EVERY_CLASS_HAS_A_KNOWN_PLACE = everyClassHasAKnownPlaceUnder(ROOT);

    /**
     * Rule 16 for any base package. The real check uses {@link #ROOT};
     * {@code ArchitectureRulesCatchViolationsTest} uses the package of the broken examples.
     */
    static ArchRule everyClassHasAKnownPlaceUnder(String base) {
        return classes().should().resideInAnyPackage(
                        base + ".configuration..",
                        base + ".shared.domain..",
                        base + ".shared.application..",
                        base + ".shared.persistence..",
                        base + ".shared.web..",
                        base + ".portfolio.web..",
                        base + ".portfolio.application..",
                        base + ".portfolio.domain..",
                        base + ".portfolio.persistence..",
                        base + ".marketdata.web..",
                        base + ".marketdata.application..",
                        base + ".marketdata.domain..",
                        base + ".marketdata.infrastructure..")
                .orShould().haveFullyQualifiedName(base + ".HexaStockApplication")
                .as("Rule 16: every production class lives in a known feature layer, shared or configuration")
                .because("a class in an unexpected package would silently escape rules 1-15; "
                        + "sub-packages inside a layer are fine, but a new feature or layer "
                        + "must be added here on purpose. Only HexaStockApplication lives in "
                        + "the root package");
    }

    // ── What is a feature? ───────────────────────────────────────────────────
    //
    // A feature is a HexaStock package that contains the layers: the part of the
    // package name before ".web", ".application", ".domain", ".persistence" or
    // ".infrastructure". For example io.github.alfredorueda.hexastock.portfolio. "shared" has
    // layers too, but it is shared code, not a feature. Library packages never
    // count, even when they have a "domain" part (org.springframework.data.domain).
    // A new feature (say, watchlist) is picked up automatically by rules 12, 13 and 15.

    private static final Pattern LAYERED_PACKAGE = Pattern.compile(
            "^(" + Pattern.quote(ROOT) + "\\..+?)\\.(web|application|domain|persistence|infrastructure)(\\..*)?$");

    /** The feature package of a class, or empty when the class is not inside a feature. */
    static Optional<String> featureOf(JavaClass javaClass) {
        Matcher matcher = LAYERED_PACKAGE.matcher(javaClass.getPackageName());
        if (!matcher.matches() || matcher.group(1).endsWith(".shared")) {
            return Optional.empty();
        }
        return Optional.of(matcher.group(1));
    }

    private static boolean isApplicationOrDomainOf(String feature, JavaClass target) {
        String pkg = target.getPackageName();
        return pkg.equals(feature + ".application") || pkg.startsWith(feature + ".application.")
                || pkg.equals(feature + ".domain") || pkg.startsWith(feature + ".domain.");
    }

    private static DescribedPredicate<JavaClass> belongToAFeature() {
        return new DescribedPredicate<>("belong to a feature") {
            @Override
            public boolean test(JavaClass javaClass) {
                return featureOf(javaClass).isPresent();
            }
        };
    }

    private static ArchCondition<JavaClass> onlyUseOtherFeaturesThroughTheirApplicationOrDomain() {
        return new ArchCondition<>("only use other features through their application or domain") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                Optional<String> own = featureOf(origin);
                for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                    JavaClass target = dependency.getTargetClass();
                    Optional<String> other = featureOf(target);
                    if (other.isPresent() && !other.equals(own) && !isApplicationOrDomainOf(other.get(), target)) {
                        events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
                    }
                }
            }
        };
    }

    private static ArchCondition<JavaClass> notDependOnOtherFeatures() {
        return new ArchCondition<>("not depend on other features") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                Optional<String> own = featureOf(origin);
                for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                    Optional<String> other = featureOf(dependency.getTargetClass());
                    if (other.isPresent() && !other.equals(own)) {
                        events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
                    }
                }
            }
        };
    }

    /**
     * Groups the classes for rule 15: one group per feature, one for shared and one for
     * configuration. Other classes (HexaStockApplication) are left out.
     */
    private static SliceAssignment featuresSharedAndConfiguration() {
        return new SliceAssignment() {
            @Override
            public SliceIdentifier getIdentifierOf(JavaClass javaClass) {
                Optional<String> feature = featureOf(javaClass);
                if (feature.isPresent()) {
                    return SliceIdentifier.of(lastPart(feature.get()));
                }
                if (resideInAPackage(ROOT + "..shared..").test(javaClass)) {
                    return SliceIdentifier.of("shared");
                }
                if (resideInAPackage(ROOT + "..configuration..").test(javaClass)) {
                    return SliceIdentifier.of("configuration");
                }
                return SliceIdentifier.ignore();
            }

            @Override
            public String getDescription() {
                return "features, shared and configuration";
            }
        };
    }

    private static String lastPart(String packageName) {
        return packageName.substring(packageName.lastIndexOf('.') + 1);
    }
}
