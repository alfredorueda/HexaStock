package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.persistence;

import io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application.SellService;

/** FORBIDDEN (rule 3): a repository that calls a service. */
public class RepositoryThatCallsAService {

    private SellService service;
}
