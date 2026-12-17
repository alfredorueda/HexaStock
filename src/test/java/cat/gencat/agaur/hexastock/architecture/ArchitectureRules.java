package cat.gencat.agaur.hexastock.architecture;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

/**
 * The architecture rules of HexaStock, written as executable checks.
 *
 * <p>HexaStock is organised <strong>by feature first</strong> ({@code portfolio},
 * {@code marketdata}) and <strong>hexagonal inside each feature</strong>
 * ({@code domain}, {@code application}, {@code adapter}). {@code shared} holds the
 * small shared kernel and {@code bootstrap} wires everything together.</p>
 *
 * <p>The rules use relative package patterns such as {@code ..domain..}, so every
 * feature follows the same rules. Rules 1&ndash;7 protect the layers inside a feature,
 * rules 8&ndash;11 protect the borders between features and rule 12 makes sure no
 * class escapes the checks by living in an unexpected package.</p>
 *
 * <p>Important: all features share one Maven module and one classpath, so a
 * forbidden import still <em>compiles</em>. These rules run as JUnit tests and make
 * the build fail during {@code ./mvnw test}. They check compiled dependencies; they
 * cannot see reflection or strings that name classes.</p>
 */
final class ArchitectureRules {

    static final String ROOT = "cat.gencat.agaur.hexastock";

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
            classes().that().resideInAPackage("..domain..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage("java..", "..domain..")
                    .as("Rule 1: the domain is plain Java")
                    .because("business rules must not depend on frameworks, databases or the web, "
                            + "so they can be understood and tested on their own");

    static final ArchRule RULE_02_DOMAIN_DOES_NOT_KNOW_OUTER_LAYERS =
            noClasses().that().resideInAPackage("..domain..")
                    .should().dependOnClassesThat().resideInAnyPackage("..application..", "..adapter..", "..bootstrap..")
                    .as("Rule 2: the domain does not know the application, the adapters or bootstrap")
                    .because("dependencies point inwards, towards the domain");

    static final ArchRule RULE_03_APPLICATION_USES_NO_FRAMEWORK =
            classes().that().resideInAPackage("..application..")
                    .should().onlyDependOnClassesThat().resideInAnyPackage(
                            "java..", "..domain..", "..application..", "jakarta.transaction..")
                    .as("Rule 3: the application layer uses no framework except @Transactional")
                    .because("use cases coordinate the domain through ports; the only technical "
                            + "annotation allowed is the standard jakarta.transaction.Transactional");

    static final ArchRule RULE_04_APPLICATION_DOES_NOT_KNOW_ADAPTERS =
            noClasses().that().resideInAPackage("..application..")
                    .should().dependOnClassesThat().resideInAnyPackage("..adapter..", "..bootstrap..")
                    .as("Rule 4: the application layer does not know adapters or bootstrap")
                    .because("adapters plug into ports; the core never chooses a concrete adapter");

    static final ArchRule RULE_05_INBOUND_ADAPTERS_CALL_USE_CASES =
            noClasses().that().resideInAPackage("..adapter.in..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..adapter.out..", "..application.port.out..", "..application.service..")
                    .as("Rule 5: inbound adapters call use cases (port.in), never services or persistence")
                    .because("a controller must not skip the use case and talk to the database or "
                            + "to a concrete service");

    static final ArchRule RULE_06_OUTBOUND_ADAPTERS_DO_NOT_CALL_INWARDS =
            noClasses().that().resideInAPackage("..adapter.out..")
                    .should().dependOnClassesThat().resideInAnyPackage(
                            "..adapter.in..", "..application.port.in..", "..application.service..")
                    .as("Rule 6: outbound adapters only implement ports; they do not call inbound adapters or use cases")
                    .because("data flows from the core to the outside through port.out interfaces");

    static final ArchRule RULE_07_ONLY_BOOTSTRAP_WIRES =
            noClasses().that().resideOutsideOfPackage("..bootstrap..")
                    .should().dependOnClassesThat().resideInAPackage("..bootstrap..")
                    .as("Rule 7: nothing depends on bootstrap")
                    .because("bootstrap is the composition root: it may know every feature, "
                            + "but no feature may know it");

    // ── Between features ─────────────────────────────────────────────────────

    static final ArchRule RULE_08_MARKETDATA_DOES_NOT_KNOW_PORTFOLIO =
            noClasses().that().resideInAPackage("..marketdata..")
                    .should().dependOnClassesThat().resideInAPackage("..portfolio..")
                    .as("Rule 8: market data does not depend on portfolio")
                    .because("quotes are useful without portfolios; the dependency goes one way only");

    static final ArchRule RULE_09_PORTFOLIO_USES_MARKETDATA_CONTRACT =
            noClasses().that().resideInAPackage("..portfolio..")
                    .should().dependOnClassesThat(resideInAPackage("..marketdata..")
                            .and(not(resideInAnyPackage("..marketdata.application.port.in..", "..marketdata.domain.."))))
                    .as("Rule 9: portfolio uses market data only through its public contract "
                            + "(GetStockPriceUseCase and its domain types)")
                    .because("the services, ports and adapters of market data are its own business");

    static final ArchRule RULE_10_ONLY_PORTFOLIO_APPLICATION_ASKS_MARKETDATA =
            noClasses().that().resideInAnyPackage("..portfolio.domain..", "..portfolio.adapter..")
                    .should().dependOnClassesThat().resideInAPackage("..marketdata..")
                    .as("Rule 10: only portfolio application code may ask market data for prices")
                    .because("the portfolio domain works with Price values; its use cases fetch the quotes");

    static final ArchRule RULE_11_SHARED_KERNEL_DOES_NOT_KNOW_FEATURES =
            noClasses().that().resideInAPackage("..shared..")
                    .should().dependOnClassesThat().resideInAnyPackage("..portfolio..", "..marketdata..", "..bootstrap..")
                    .as("Rule 11: the shared kernel does not depend on any feature")
                    .because("shared code is used by every feature, so it must not point back to one of them");

    static final ArchRule RULE_11B_FEATURES_ARE_FREE_OF_CYCLES =
            slices().matching(ROOT + ".(*)..")
                    .should().beFreeOfCycles()
                    .as("Rule 11b: features, shared and bootstrap have no dependency cycles");

    // ── Coverage: no class hides from the rules ──────────────────────────────

    static final ArchRule RULE_12_EVERY_CLASS_HAS_A_KNOWN_PLACE =
            classes().should().resideInAnyPackage(
                            ROOT,
                            ROOT + ".bootstrap",
                            ROOT + ".shared.domain",
                            ROOT + ".shared.application",
                            ROOT + ".shared.adapter.in.web",
                            ROOT + ".portfolio.domain",
                            ROOT + ".portfolio.application.port.in",
                            ROOT + ".portfolio.application.port.out",
                            ROOT + ".portfolio.application.service",
                            ROOT + ".portfolio.application.exception",
                            ROOT + ".portfolio.adapter.in.web",
                            ROOT + ".portfolio.adapter.out.persistence.jpa..",
                            ROOT + ".portfolio.adapter.out.persistence.mongodb..",
                            ROOT + ".marketdata.domain",
                            ROOT + ".marketdata.application.port.in",
                            ROOT + ".marketdata.application.port.out",
                            ROOT + ".marketdata.application.service",
                            ROOT + ".marketdata.adapter.in.web",
                            ROOT + ".marketdata.adapter.out.provider")
                    .as("Rule 12: every production class lives in a known feature layer, shared or bootstrap")
                    .because("a class in an unexpected package would silently escape rules 1-11; "
                            + "add new packages here on purpose");
}
