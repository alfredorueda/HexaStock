package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.domain;

import org.springframework.data.domain.AbstractAggregateRoot;

/**
 * FORBIDDEN (rules 5 and 9): a domain class that extends a Spring Data class.
 *
 * <p>The Spring Data package is called {@code org.springframework.data.domain}. Rule 5
 * still rejects it, because the rules only treat {@code domain} packages inside
 * HexaStock as domain code.</p>
 */
public class PortfolioThatUsesSpringData extends AbstractAggregateRoot<PortfolioThatUsesSpringData> {
}
