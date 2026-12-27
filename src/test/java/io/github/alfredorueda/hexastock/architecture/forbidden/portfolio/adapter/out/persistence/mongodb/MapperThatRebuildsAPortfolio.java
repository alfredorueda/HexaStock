package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.adapter.out.persistence.mongodb;

import io.github.alfredorueda.hexastock.portfolio.domain.Holding;
import io.github.alfredorueda.hexastock.portfolio.domain.HoldingId;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

import java.time.LocalDateTime;

/** ALLOWED by rule 13: a persistence mapper rebuilds a stored portfolio. */
public class MapperThatRebuildsAPortfolio {

    Portfolio toDomain() {
        Portfolio portfolio = new Portfolio(PortfolioId.of("p-1"), UserId.of("user-alice"), "Savings", Money.of("100.00"), LocalDateTime.now());
        portfolio.addHolding(new Holding(HoldingId.of("h-1"), Ticker.of("AAPL")));
        return portfolio;
    }
}
