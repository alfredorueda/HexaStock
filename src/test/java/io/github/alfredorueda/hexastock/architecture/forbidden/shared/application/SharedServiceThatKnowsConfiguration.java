package io.github.alfredorueda.hexastock.architecture.forbidden.shared.application;

import io.github.alfredorueda.hexastock.architecture.forbidden.configuration.AppConfiguration;

/** FORBIDDEN (rules 10 and 14): shared code that depends on the configuration package. */
public class SharedServiceThatKnowsConfiguration {

    private AppConfiguration configuration;
}
