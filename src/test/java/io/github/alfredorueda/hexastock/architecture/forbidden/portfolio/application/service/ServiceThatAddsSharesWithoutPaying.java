package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application.service;

import io.github.alfredorueda.hexastock.portfolio.domain.Lot;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

/** BREAKS rule 13: application code adds a stored lot, so shares arrive and no cash leaves. */
public class ServiceThatAddsSharesWithoutPaying {

    void giveShares(Portfolio portfolio, Lot lot) {
        portfolio.getHolding(Ticker.of("AAPL")).addLotFromPersistence(lot);
    }
}
