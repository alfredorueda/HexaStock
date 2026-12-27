package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application;

import org.springframework.web.server.ResponseStatusException;

/**
 * FORBIDDEN (rule 6): an application exception that extends Spring's
 * {@code ResponseStatusException}, so the service, not the controller, decides the HTTP
 * status. The status is a plain {@code int}, so there is no {@code HttpStatus} import to
 * give it away.
 */
public class ExceptionThatCarriesAnHttpStatus extends ResponseStatusException {

    public ExceptionThatCarriesAnHttpStatus(String portfolioId) {
        super(404, "Portfolio " + portfolioId + " not found", null);
    }
}
