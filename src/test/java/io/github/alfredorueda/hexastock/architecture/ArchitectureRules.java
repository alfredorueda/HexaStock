package io.github.alfredorueda.hexastock.architecture;

import io.github.alfredorueda.hexastock.portfolio.domain.Holding;
import io.github.alfredorueda.hexastock.portfolio.domain.HoldingId;
import io.github.alfredorueda.hexastock.portfolio.domain.Lot;
import io.github.alfredorueda.hexastock.portfolio.domain.LotId;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.AccessTarget;
import com.tngtech.archunit.core.domain.JavaAccess;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * The architecture rules of HexaStock, written as executable checks.
 *
 * <p>HexaStock is organized <strong>by feature first</strong> ({@code portfolio},
 * {@code marketdata}, {@code identity}) and <strong>hexagonal inside each feature</strong>
 * ({@code domain}, {@code application}, {@code adapter}). {@code shared} holds the
 * small shared kernel and {@code bootstrap} wires everything together.</p>
 *
 * <p>The rules use package patterns such as {@code ROOT + "..domain.."}: any
 * {@code domain} package inside HexaStock, so every feature follows the same rules.
 * The patterns start at {@link #ROOT} on purpose. Libraries have packages called
 * {@code domain} too (Spring Data's {@code Page} lives in
 * {@code org.springframework.data.domain}), and they must not count as ours.</p>
 *
 * <p>Rules 1&ndash;7 and 6b protect the layers inside a feature, rules 8&ndash;11b protect
 * the borders between features and rule 12 makes sure no class escapes the checks
 * by living in an unexpected package. Rule 13 protects the Portfolio aggregate: only
 * the persistence adapters may rebuild a stored portfolio. Rule 14 makes every portfolio
 * use case take the signed-in user first. Rules 9 and 10 find features by their layers,
 * so a new feature is checked without editing them.</p>
 *
 * <p>Important: all features share one Maven module and one classpath, so a
 * forbidden import still <em>compiles</em>. These rules run as JUnit tests and make
 * the build fail during {@code ./mvnw test}. They check compiled dependencies; they
 * cannot see reflection, strings that name classes, or compile-time constants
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

    // ── Inside every feature: dependencies point inwards ────────────────────

    static final ArchRule RULE_01_DOMAIN_IS_PLAIN_JAVA =
            classes().that().resideInAPackage(ROOT + "..domain..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage("java..", ROOT + "..domain..")
                    .as("Rule 1: the domain is plain Java")
                    .because("business rules must not depend on frameworks, databases or the web, "
                            + "so they can be understood and tested on their own");

    static final ArchRule RULE_02_DOMAIN_DOES_NOT_KNOW_OUTER_LAYERS =
            noClasses().that().resideInAPackage(ROOT + "..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            ROOT + "..application..", ROOT + "..adapter..", ROOT + "..bootstrap..")
                    .as("Rule 2: the domain does not know the application, the adapters or bootstrap")
                    .because("dependencies point inwards, towards the domain");

    static final ArchRule RULE_03_APPLICATION_USES_NO_FRAMEWORK =
            classes().that().resideInAPackage(ROOT + "..application..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "java..", ROOT + "..domain..", ROOT + "..application..", "jakarta.transaction..")
                    .as("Rule 3: the application layer uses no framework except @Transactional")
                    .because("use cases coordinate the domain through ports; the only technical "
                            + "annotation allowed is the standard jakarta.transaction.Transactional");

    static final ArchRule RULE_04_APPLICATION_DOES_NOT_KNOW_ADAPTERS =
            noClasses().that().resideInAPackage(ROOT + "..application..")
                    .should().dependOnClassesThat().resideInAnyPackage(ROOT + "..adapter..", ROOT + "..bootstrap..")
                    .as("Rule 4: the application layer does not know adapters or bootstrap")
                    .because("adapters plug into ports; the core never chooses a concrete adapter");

    static final ArchRule RULE_05_INBOUND_ADAPTERS_CALL_USE_CASES =
            noClasses().that().resideInAPackage(ROOT + "..adapter.in..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            ROOT + "..adapter.out..", ROOT + "..application.port.out..", ROOT + "..application.service..")
                    .as("Rule 5: inbound adapters call use cases (port.in), never services or persistence")
                    .because("a controller must not skip the use case and talk to the database or "
                            + "to a concrete service");

    static final ArchRule RULE_06_OUTBOUND_ADAPTERS_DO_NOT_CALL_INWARDS =
            noClasses().that().resideInAPackage(ROOT + "..adapter.out..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            ROOT + "..adapter.in..", ROOT + "..application.port.in..", ROOT + "..application.service..")
                    .as("Rule 6: outbound adapters only implement ports; they do not call inbound adapters or use cases")
                    .because("data flows from the core to the outside through port.out interfaces");

    static final ArchRule RULE_06B_OUTBOUND_ADAPTERS_ARE_INDEPENDENT =
            CompositeArchRule.of(slices().matching(ROOT + "..(*).adapter.out.(*)..").should().notDependOnEachOther())
                    .and(slices().matching(ROOT + "..(*).adapter.out.(*).(*)..").should().notDependOnEachOther())
                    .as("Rule 6b: outbound adapters (for example JPA and MongoDB) do not depend on each other")
                    .because("each one is a separate technology behind the same port; "
                            + "either can be switched off or replaced without touching the other");

    static final ArchRule RULE_07_ONLY_BOOTSTRAP_WIRES =
            noClasses().that().resideOutsideOfPackage(ROOT + "..bootstrap..")
                    .should().dependOnClassesThat().resideInAPackage(ROOT + "..bootstrap..")
                    .as("Rule 7: nothing depends on bootstrap")
                    .because("bootstrap is the composition root: it may know every feature, "
                            + "but no feature may know it");

    // ── Between features ─────────────────────────────────────────────────────

    static final ArchRule RULE_08_MARKETDATA_DOES_NOT_KNOW_PORTFOLIO =
            noClasses().that().resideInAPackage(ROOT + "..marketdata..")
                    .should().dependOnClassesThat().resideInAPackage(ROOT + "..portfolio..")
                    .as("Rule 8: market data does not depend on portfolio")
                    .because("quotes are useful without portfolios; the dependency goes one way only");

    static final ArchRule RULE_09_FEATURES_MEET_THROUGH_PUBLIC_CONTRACTS =
            classes().that(belongToAFeature())
                    .should(onlyUseOtherFeaturesThroughTheirPublicContract())
                    .as("Rule 9: a feature uses another feature only through its public contract "
                            + "(application.port.in and domain)")
                    .because("the services, ports and adapters of a feature are its own business; "
                            + "for example, portfolio asks for prices through GetStockPriceUseCase");

    static final ArchRule RULE_10_ONLY_APPLICATION_CODE_USES_OTHER_FEATURES =
            classes().that(belongToAFeature()).and(resideInAnyPackage(ROOT + "..domain..", ROOT + "..adapter.."))
                    .should(notDependOnOtherFeatures())
                    .as("Rule 10: inside a feature, only the application layer uses other features")
                    .because("the domain works with its own values and adapters translate technology; "
                            + "use cases are the place that coordinates features");

    static final ArchRule RULE_11_SHARED_KERNEL_DOES_NOT_KNOW_FEATURES =
            classes().that().resideInAPackage(ROOT + "..shared..")
                    .should(notDependOnOtherFeatures())
                    .andShould().onlyDependOnClassesThat(not(resideInAPackage(ROOT + "..bootstrap..")))
                    .as("Rule 11: the shared kernel does not depend on any feature or on bootstrap")
                    .because("shared code is used by every feature, so it must not point back to one of them");

    static final ArchRule RULE_11B_FEATURES_ARE_FREE_OF_CYCLES =
            slices().matching(ROOT + ".(*)..")
                    .should().beFreeOfCycles()
                    .as("Rule 11b: features, shared and bootstrap have no dependency cycles");

    // ── Inside the Portfolio aggregate ───────────────────────────────────────

    /*
     * The methods that change a Holding or a Lot are package-private, so the compiler keeps
     * them inside portfolio.domain. Rebuilding a stored portfolio cannot work that way: the
     * mappers live in the persistence adapters, another package. This rule keeps every other
     * class away from the rebuild methods, which skip the business rules.
     */
    static final ArchRule RULE_13_ONLY_PERSISTENCE_REBUILDS_A_PORTFOLIO =
            noClasses().that().resideOutsideOfPackages(
                            ROOT + "..portfolio.domain..", ROOT + "..portfolio.adapter.out.persistence..")
                    .should().accessTargetWhere(rebuildsAStoredPortfolio())
                    .as("Rule 13: only the persistence adapters rebuild a stored portfolio")
                    .because("a rebuild skips the business rules: addLotFromPersistence adds shares "
                            + "without taking any cash, so everywhere else a portfolio changes only "
                            + "through its business methods");

    // ── Portfolios are private ───────────────────────────────────────────────

    static final ArchRule RULE_14_PORTFOLIO_USE_CASES_ASK_WHO_IS_CALLING =
            methods().that().areDeclaredInClassesThat().resideInAPackage(ROOT + "..portfolio.application.port.in..")
                    // Use cases are interfaces. The records they take and return may live next to them.
                    .and().areDeclaredInClassesThat().areInterfaces()
                    .should(takeTheUserFirst())
                    .as("Rule 14: every portfolio use case takes the signed-in user first")
                    .because("a portfolio is private to its owner; a use case that is not told who is "
                            + "asking cannot check it, and forgetting is easy when a new one is added");

    // ── Coverage: no class hides from the rules ──────────────────────────────

    static final ArchRule RULE_12_EVERY_CLASS_HAS_A_KNOWN_PLACE =
            classes().should().resideInAnyPackage(
                            ROOT + ".bootstrap..",
                            ROOT + ".shared.domain..",
                            ROOT + ".shared.application..",
                            ROOT + ".shared.adapter.in.web..",
                            ROOT + ".portfolio.domain..",
                            ROOT + ".portfolio.application.port.in..",
                            ROOT + ".portfolio.application.port.out..",
                            ROOT + ".portfolio.application.service..",
                            ROOT + ".portfolio.application.exception..",
                            ROOT + ".portfolio.adapter.in.web..",
                            ROOT + ".portfolio.adapter.out.persistence.jpa..",
                            ROOT + ".portfolio.adapter.out.persistence.mongodb..",
                            ROOT + ".identity.domain..",
                            ROOT + ".identity.application.port.in..",
                            ROOT + ".identity.application.port.out..",
                            ROOT + ".identity.application.service..",
                            ROOT + ".identity.application.exception..",
                            ROOT + ".identity.adapter.in.web..",
                            ROOT + ".identity.adapter.out.security..",
                            ROOT + ".identity.adapter.out.persistence.jpa..",
                            ROOT + ".identity.adapter.out.persistence.mongodb..",
                            ROOT + ".marketdata.domain..",
                            ROOT + ".marketdata.application.port.in..",
                            ROOT + ".marketdata.application.port.out..",
                            ROOT + ".marketdata.application.service..",
                            ROOT + ".marketdata.adapter.in.web..",
                            ROOT + ".marketdata.adapter.out.provider..")
                    .orShould().haveFullyQualifiedName(ROOT + ".HexaStockApplication")
                    .as("Rule 12: every production class lives in a known feature layer, shared or bootstrap")
                    .because("a class in an unexpected package would silently escape rules 1-11; "
                            + "sub-packages inside a layer are fine, but a new feature or layer "
                            + "must be added here on purpose. Only HexaStockApplication lives in "
                            + "the root package");

    // ── What is a feature? ───────────────────────────────────────────────────
    //
    // A feature is a HexaStock package that contains the hexagonal layers: the part
    // of the package name before ".domain", ".application" or ".adapter". For
    // example io.github.alfredorueda.hexastock.portfolio. "shared" has layers too, but it
    // is the shared kernel, not a feature. Library packages never count, even when
    // they have a "domain" part (org.springframework.data.domain). A new feature
    // (say, watchlist) is picked up automatically by rules 9 and 10.

    private static final Pattern LAYERED_PACKAGE =
            Pattern.compile("^(" + Pattern.quote(ROOT) + "\\..+?)\\.(domain|application|adapter)(\\..*)?$");

    /** The feature package of a class, or empty when the class is not inside a feature. */
    static Optional<String> featureOf(JavaClass javaClass) {
        Matcher matcher = LAYERED_PACKAGE.matcher(javaClass.getPackageName());
        if (!matcher.matches() || matcher.group(1).endsWith(".shared")) {
            return Optional.empty();
        }
        return Optional.of(matcher.group(1));
    }

    /**
     * The rebuild methods: {@code Portfolio.addHolding}, {@code Holding.addLotFromPersistence}
     * and the constructors that take a stored id. A method reference counts as well as a call.
     */
    private static DescribedPredicate<JavaAccess<?>> rebuildsAStoredPortfolio() {
        return DescribedPredicate.describe("a method that rebuilds a stored portfolio",
                access -> isRebuild(access.getTarget()));
    }

    private static boolean isRebuild(AccessTarget target) {
        return isMethod(target, Portfolio.class, "addHolding")
                || isMethod(target, Holding.class, "addLotFromPersistence")
                || isConstructorWithId(target, Portfolio.class, PortfolioId.class)
                || isConstructorWithId(target, Holding.class, HoldingId.class)
                || isConstructorWithId(target, Lot.class, LotId.class);
    }

    private static boolean isMethod(AccessTarget target, Class<?> owner, String name) {
        return target.getOwner().isEquivalentTo(owner) && target.getName().equals(name);
    }

    private static boolean isConstructorWithId(AccessTarget target, Class<?> owner, Class<?> idType) {
        return target.getOwner().isEquivalentTo(owner)
                && target instanceof AccessTarget.CodeUnitAccessTarget codeUnit
                && codeUnit.getName().equals("<init>")
                && !codeUnit.getRawParameterTypes().isEmpty()
                && codeUnit.getRawParameterTypes().get(0).isEquivalentTo(idType);
    }

    private static boolean isPublicContractOf(String feature, JavaClass target) {
        String pkg = target.getPackageName();
        return pkg.equals(feature + ".domain") || pkg.startsWith(feature + ".domain.")
                || pkg.equals(feature + ".application.port.in") || pkg.startsWith(feature + ".application.port.in.");
    }

    private static ArchCondition<JavaMethod> takeTheUserFirst() {
        return new ArchCondition<>("take a UserId as the first parameter") {
            @Override
            public void check(JavaMethod method, ConditionEvents events) {
                var parameters = method.getRawParameterTypes();
                if (parameters.isEmpty() || !parameters.get(0).isEquivalentTo(UserId.class)) {
                    events.add(SimpleConditionEvent.violated(method,
                            method.getFullName() + " does not say which user is asking"));
                }
            }
        };
    }

    private static DescribedPredicate<JavaClass> belongToAFeature() {
        return new DescribedPredicate<>("belong to a feature") {
            @Override
            public boolean test(JavaClass javaClass) {
                return featureOf(javaClass).isPresent();
            }
        };
    }

    private static ArchCondition<JavaClass> onlyUseOtherFeaturesThroughTheirPublicContract() {
        return new ArchCondition<>("only use other features through their public contract") {
            @Override
            public void check(JavaClass origin, ConditionEvents events) {
                Optional<String> own = featureOf(origin);
                for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
                    JavaClass target = dependency.getTargetClass();
                    Optional<String> other = featureOf(target);
                    if (other.isPresent() && !other.equals(own) && !isPublicContractOf(other.get(), target)) {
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
}
