package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.persistence;

import org.springframework.data.domain.Sort;

/**
 * ALLOWED: the persistence layer may use Spring Data. {@code org.springframework.data.domain}
 * is a library package, not the domain of another HexaStock feature.
 */
public class SortedPortfolioQuery {

    private final Sort order = Sort.by("ownerName");
}
