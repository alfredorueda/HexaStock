package cat.gencat.agaur.hexastock.architecture.forbidden.shared.application;

import cat.gencat.agaur.hexastock.architecture.forbidden.config.AppConfiguration;

/** FORBIDDEN (rules 9 and 13): shared code that depends on config. */
public class SharedServiceThatKnowsConfig {

    private AppConfiguration configuration;
}
