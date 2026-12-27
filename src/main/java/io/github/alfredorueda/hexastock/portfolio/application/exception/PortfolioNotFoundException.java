package io.github.alfredorueda.hexastock.portfolio.application.exception;

/**
 * PortfolioNotFoundException indicates that the user has no portfolio with the requested ID.
 *
 * <p>This is an <strong>application-layer</strong> exception: it is thrown by application
 * services while they load the portfolio, so it guards a precondition of the use case
 * rather than a domain invariant.</p>
 *
 * <p>There are two reasons, and both give the same answer on purpose:</p>
 * <ul>
 *   <li>No portfolio has that ID</li>
 *   <li>The portfolio exists but belongs to somebody else, who should not be revealed</li>
 * </ul>
 */
public class PortfolioNotFoundException extends RuntimeException {

    /**
     * Constructs a new PortfolioNotFoundException with a message indicating which portfolio ID was not found.
     *
     * @param portfolioId The ID of the portfolio that could not be found
     */
    public PortfolioNotFoundException(String portfolioId) {
        super("Portfolio not found with id: " + portfolioId);
    }
}
