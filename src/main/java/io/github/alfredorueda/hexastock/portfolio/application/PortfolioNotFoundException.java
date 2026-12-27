package io.github.alfredorueda.hexastock.portfolio.application;

/**
 * Thrown by the services when no portfolio has the requested id.
 *
 * <p>It belongs to the application layer, not to the domain: "this id does not exist"
 * is found out while loading data, before any business rule runs. The web layer answers
 * {@code 404 Portfolio Not Found}.</p>
 */
public class PortfolioNotFoundException extends RuntimeException {

    /**
     * @param portfolioId the id that was not found
     */
    public PortfolioNotFoundException(String portfolioId) {
        super("Portfolio not found with id: " + portfolioId);
    }
}
