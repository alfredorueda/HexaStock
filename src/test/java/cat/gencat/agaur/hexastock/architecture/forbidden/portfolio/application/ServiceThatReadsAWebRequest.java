package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.application;

import cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.web.TradeRequest;

/** FORBIDDEN (rule 1): a service that depends on a web request class. */
public class ServiceThatReadsAWebRequest {

    public void sell(TradeRequest request) {
    }
}
