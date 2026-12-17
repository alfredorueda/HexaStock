package cat.gencat.agaur.hexastock.architecture.forbidden.shared.application;

import cat.gencat.agaur.hexastock.architecture.forbidden.bootstrap.AppWiring;

/** FORBIDDEN (rule 11): the shared kernel must not depend on bootstrap. */
public class SharedServiceThatKnowsBootstrap {

    private AppWiring wiring;
}
