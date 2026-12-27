/**
 * Deliberately broken classes (and a few allowed ones, for contrast) used only by
 * {@code ArchitectureRulesCatchViolationsTest}.
 *
 * <p>They live in the test tree and are never imported by the production
 * architecture checks. Their package names copy the real layout
 * ({@code portfolio.domain}, {@code portfolio.web}, ...) so that the real rules
 * apply to them.</p>
 *
 * <p>They carry no Spring stereotypes and no {@code @Entity}: Spring Boot scans every
 * package under {@code io.github.alfredorueda.hexastock} for beans and entities, also in
 * the test tree, and these examples must not end up in the running application.</p>
 */
package io.github.alfredorueda.hexastock.architecture.forbidden;
