package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.DomainException;

/**
 * ConflictQuantityException indicates that a stock operation was attempted with a quantity
 * that conflicts with available shares.
 * 
 * <p>In DDD terms, this is a domain exception: {@link Holding} and {@link Lot} throw it,
 * not the application services. This happens when:</p>
 * <ul>
 *   <li>A stock sale is attempted for more shares than are owned</li>
 *   <li>A lot reduction is attempted for more shares than remain in the lot</li>
 * </ul>
 * 
 * <p>It enforces the business rule that you cannot sell or reduce more shares than you own,
 * maintaining the integrity of the portfolio's holdings.</p>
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