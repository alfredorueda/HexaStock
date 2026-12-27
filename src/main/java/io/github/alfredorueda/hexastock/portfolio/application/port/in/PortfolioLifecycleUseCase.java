package io.github.alfredorueda.hexastock.portfolio.application.port.in;

import io.github.alfredorueda.hexastock.portfolio.domain.Portfolio;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.shared.domain.UserId;
import java.util.List;

/**
 * Primary port for portfolio lifecycle operations: creation, retrieval, and listing.
 *
 * <p>In hexagonal architecture terms, this is a <strong>driving port</strong> (input port)
 * that defines how the outside world can interact with the application core for
 * portfolio lifecycle management.</p>
 *
 * <p>This interface was extracted from the former {@code PortfolioManagementUseCase}
 * to satisfy the <strong>Interface Segregation Principle</strong>: clients that only
 * need portfolio CRUD operations are not forced to depend on cash management methods.</p>
 *
 * @see CashManagementUseCase
 */
public interface PortfolioLifecycleUseCase {

    /**
     * Creates a new portfolio.
     *
     * @param user The signed-in user, who becomes the owner
     * @param name The name the user gives it
     * @return The newly created Portfolio domain object
     */
    Portfolio createPortfolio(UserId user, String name);

    /**
     * Retrieves one of the user's portfolios.
     *
     * @param user The signed-in user
     * @param id The unique identifier of the portfolio to retrieve
     * @return The requested Portfolio domain object
     * @throws PortfolioNotFoundException if the user has no such portfolio
     */
    Portfolio getPortfolio(UserId user, PortfolioId id);

    /**
     * Retrieves the user's portfolios, and nobody else's.
     *
     * @param user The signed-in user
     * @return List of the Portfolio domain objects that belong to the user
     */
    List<Portfolio> getPortfolios(UserId user);
}
