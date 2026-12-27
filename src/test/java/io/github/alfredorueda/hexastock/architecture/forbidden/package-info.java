/**
 * Deliberately broken classes (and a few allowed ones, for contrast) used only by
 * {@code ArchitectureRulesCatchViolationsTest}.
 *
 * <p>They live in the test tree, carry no Spring annotations and are never imported
 * by the production architecture checks. Their package names copy the real layout
 * ({@code portfolio.domain}, {@code portfolio.adapter.in.web}, ...) so that the real
 * rules apply to them.</p>
 */
package io.github.alfredorueda.hexastock.architecture.forbidden;
