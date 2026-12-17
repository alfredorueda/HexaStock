package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.domain;

/** FORBIDDEN (rule 1): a domain class that depends on a Spring type. */
public class PortfolioThatUsesSpring {

    private org.springframework.context.ApplicationContext context;
}
