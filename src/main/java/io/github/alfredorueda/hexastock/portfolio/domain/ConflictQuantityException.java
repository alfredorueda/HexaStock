package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.DomainException;

/**
 * Thrown when a sale asks for more shares than the portfolio owns.
 *
 * <p>The entities throw it in two places:</p>
 * <ul>
 *   <li>{@link Holding}: a sale of more shares than the holding has;</li>
 *   <li>{@link Lot}: a reduction of more shares than the lot has left.</li>
 * </ul>
 *
 * <p>It enforces the rule that you cannot sell what you do not own. The web layer
 * answers {@code 409 Conflict Quantity}.</p>
 */
public class ConflictQuantityException extends DomainException {

    /**
     * Constructs a new ConflictQuantityException with the specified detail message.
     *
     * @param message The detail message explaining the quantity conflict
     */
    public ConflictQuantityException(String message) {
        super(message);
    }
}
