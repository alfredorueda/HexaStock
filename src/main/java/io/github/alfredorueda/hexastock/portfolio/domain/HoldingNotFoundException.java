package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.DomainException;

/**
 * Thrown when a portfolio is asked for a stock it has never owned, for example
 * when selling a ticker that was never bought.
 *
 * <p>The web layer answers {@code 404 Holding Not Found}.</p>
 */
public class HoldingNotFoundException extends DomainException {

    /**
     * @param message which holding was not found
     */
    public HoldingNotFoundException(String message) {
        super(message);
    }
}
