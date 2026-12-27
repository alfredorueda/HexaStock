package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application;

import jakarta.persistence.EntityManager;

/** FORBIDDEN (rule 8): a service that runs JPA queries itself instead of asking a repository. */
public class ServiceThatUsesTheEntityManager {

    private EntityManager entityManager;
}
