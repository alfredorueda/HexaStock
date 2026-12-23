package cat.gencat.agaur.hexastock.architecture.forbidden.portfolio.adapter.out.persistence.mongodb;

import cat.gencat.agaur.hexastock.portfolio.domain.Holding;
import cat.gencat.agaur.hexastock.portfolio.domain.HoldingId;
import cat.gencat.agaur.hexastock.portfolio.domain.Portfolio;
import cat.gencat.agaur.hexastock.portfolio.domain.PortfolioId;
import cat.gencat.agaur.hexastock.shared.domain.Money;
import cat.gencat.agaur.hexastock.shared.domain.Ticker;
import cat.gencat.agaur.hexastock.shared.domain.UserId;

import java.time.LocalDateTime;

/** ALLOWED by rule 13: a persistence mapper rebuilds a stored portfolio. */
public class MapperThatRebuildsAPortfolio {

    Portfolio toDomain() {
        Portfolio portfolio = new Portfolio(PortfolioId.of("p-1"), UserId.of("user-alice"), "Savings", Money.of("100.00"), LocalDateTime.now());
        portfolio.addHolding(new Holding(HoldingId.of("h-1"), Ticker.of("AAPL")));
        return portfolio;
    }
}
