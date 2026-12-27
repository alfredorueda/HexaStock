package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.adapter.out.persistence.jpa;

import org.springframework.data.domain.Sort;

/**
 * ALLOWED: an outbound adapter may use Spring Data. {@code org.springframework.data.domain}
 * is a library package, not another HexaStock feature.
 */
public class SortedPortfolioQuery {

    private final Sort order = Sort.by("name");
}
