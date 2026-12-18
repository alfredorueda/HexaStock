package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.application.service;

import cat.gencat.agaur.hexastock.portfolio.domain.Lot;
import cat.gencat.agaur.hexastock.portfolio.domain.Portfolio;
import cat.gencat.agaur.hexastock.shared.domain.Ticker;

/** BREAKS rule 13: application code adds a stored lot, so shares arrive and no cash leaves. */
public class ServiceThatAddsSharesWithoutPaying {

    void giveShares(Portfolio portfolio, Lot lot) {
        portfolio.getHolding(Ticker.of("AAPL")).addLotFromPersistence(lot);
    }
}
