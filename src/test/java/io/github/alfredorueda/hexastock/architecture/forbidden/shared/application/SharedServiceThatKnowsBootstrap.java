package io.github.alfredorueda.hexastock.architecture.forbidden.shared.application;

import io.github.alfredorueda.hexastock.architecture.forbidden.bootstrap.AppWiring;

/** FORBIDDEN (rule 11): the shared kernel must not depend on bootstrap. */
public class SharedServiceThatKnowsBootstrap {

    private AppWiring wiring;
}
