package cat.gencat.agaur.hexastock.portfolio.application.service;

import cat.gencat.agaur.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import cat.gencat.agaur.hexastock.portfolio.application.port.out.PortfolioPort;
import cat.gencat.agaur.hexastock.portfolio.domain.Portfolio;
import cat.gencat.agaur.hexastock.portfolio.domain.PortfolioId;
import cat.gencat.agaur.hexastock.shared.domain.UserId;

/**
 * The only way a use case loads a portfolio: on behalf of a user, and only if it is theirs.
 *
 * <p>Somebody else's portfolio and one that does not exist give the same error. A
 * different answer would tell a stranger which ids are real.</p>
 */
final class OwnedPortfolios {

    private final PortfolioPort portfolioPort;

    OwnedPortfolios(PortfolioPort portfolioPort) {
        this.portfolioPort = portfolioPort;
    }

    Portfolio load(UserId user, PortfolioId portfolioId) {
        return portfolioPort.getPortfolioById(portfolioId)
                .filter(portfolio -> portfolio.belongsTo(user))
                .orElseThrow(() -> new PortfolioNotFoundException(portfolioId.value()));
    }
}
