package cat.gencat.agaur.hexastock.architecture.forbidden.shared.application;

import cat.gencat.agaur.hexastock.architecture.forbidden.configuration.AppConfiguration;

/** FORBIDDEN (rules 9 and 13): shared code that depends on the configuration package. */
public class SharedServiceThatKnowsConfiguration {

    private AppConfiguration configuration;
}
