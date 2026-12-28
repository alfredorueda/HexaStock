package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.domain;

import jakarta.persistence.EntityManager;

/** FORBIDDEN (rule 5): a mapped entity must leave persistence operations to the repository. */
public class PortfolioThatUsesEntityManager {

    public void save(EntityManager manager) {
        manager.persist(this);
    }
}
