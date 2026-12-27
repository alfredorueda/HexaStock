package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application;

import org.springframework.http.ResponseEntity;

/** FORBIDDEN (rule 6): a service that builds HTTP responses; that is the controller's job. */
public class ServiceThatAnswersHttp {

    public ResponseEntity<String> sell() {
        return ResponseEntity.ok("sold");
    }
}
