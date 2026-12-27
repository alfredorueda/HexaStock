package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.domain;

/** FORBIDDEN (rule 5): a domain class that depends on a Spring type. */
public class PortfolioThatUsesSpring {

    private org.springframework.context.ApplicationContext context;
}
