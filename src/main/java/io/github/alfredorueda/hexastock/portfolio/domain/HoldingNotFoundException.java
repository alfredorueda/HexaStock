package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.DomainException;

/**
 * The portfolio has no holding of the stock that somebody wants to sell.
 *
 * <p>In DDD terms, this is a domain exception: {@link Portfolio#sell} throws it before
 * anything changes, so the portfolio stays as it was.</p>
 */
public class HoldingNotFoundException extends DomainException {
    /**
     * Constructs a new HoldingNotFoundException with the specified detail message.
     *
     * @param message The detail message that names the stock
     */
    public HoldingNotFoundException(String message) {
        super(message);
    }
}
