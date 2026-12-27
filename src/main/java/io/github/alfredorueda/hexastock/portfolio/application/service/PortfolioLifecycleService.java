package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioLifecycleUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import jakarta.transaction.Transactional;
import java.util.List;

/**
 * Application service for portfolio lifecycle operations: creation, retrieval, and listing.
 *
 * <p>In hexagonal architecture terms, this is an <strong>application service</strong> that:
 * <ul>
 *   <li>Implements a primary port ({@link PortfolioLifecycleUseCase}) to be used by driving adapters</li>
 *   <li>Uses a secondary port ({@link PortfolioPort}) to communicate with driven adapters</li>
 * </ul>
 * </p>
 *
 * <p>This service was extracted from the former {@code PortfolioManagementService} together with
 * {@link CashManagementService} to improve Interface Segregation.</p>
 *
 * @see CashManagementService
 */
@Transactional
public class PortfolioLifecycleService implements PortfolioLifecycleUseCase {

    private final PortfolioPort portfolioPort;
    private final OwnedPortfolios ownedPortfolios;

    public PortfolioLifecycleService(PortfolioPort portfolioPort) {
        this.portfolioPort = portfolioPort;
        this.ownedPortfolios = new OwnedPortfolios(portfolioPort);
    }

    @Override
    public Portfolio createPortfolio(UserId user, String name) {
        Portfolio portfolio = Portfolio.create(user, name);
        portfolioPort.createPortfolio(portfolio);
        return portfolio;
    }

    @Override
    public Portfolio getPortfolio(UserId user, PortfolioId portfolioId) {
        return ownedPortfolios.load(user, portfolioId);
    }

    @Override
    public List<Portfolio> getPortfolios(UserId user) {
        return portfolioPort.getPortfoliosOf(user);
    }
}
