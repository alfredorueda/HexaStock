package io.github.alfredorueda.hexastock.portfolio.application;

import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.persistence.PortfolioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Creates portfolios and reads them back.
 *
 * <p>Reads use {@code findById}, without a lock: they change nothing, so they do not
 * need to wait for other requests.</p>
 */
@Service
public class PortfolioLifecycleService {

    private final PortfolioRepository portfolios;

    public PortfolioLifecycleService(PortfolioRepository portfolios) {
        this.portfolios = portfolios;
    }

    /**
     * Creates and saves a new, empty portfolio.
     *
     * @param ownerName the name of the owner
     * @return the new portfolio, with its generated id
     */
    @Transactional
    public CreatePortfolioResponse createPortfolio(String ownerName) {
        Portfolio portfolio = Portfolio.create(ownerName);
        portfolios.save(portfolio);
        return CreatePortfolioResponse.from(portfolio);
    }

    /**
     * @throws PortfolioNotFoundException if there is no portfolio with this id
     */
    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolio(String portfolioId) {
        Portfolio portfolio = portfolios.findById(portfolioId)
                .orElseThrow(() -> new PortfolioNotFoundException(portfolioId));
        return PortfolioResponse.from(portfolio);
    }

    @Transactional(readOnly = true)
    public List<PortfolioResponse> getAllPortfolios() {
        return portfolios.findAll().stream()
                .map(PortfolioResponse::from)
                .toList();
    }
}
