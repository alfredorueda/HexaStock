package io.github.alfredorueda.hexastock.shared.domain;

/**
 * InvalidQuantityException indicates that a stock operation was attempted with an invalid quantity of shares.
 * 
 * <p>In DDD terms, this is a domain exception: the domain objects throw it, not the
 * application services. This happens when:</p>
 * <ul>
 *   <li>A stock purchase is attempted with a non-positive quantity</li>
 *   <li>A stock sale is attempted with a non-positive quantity</li>
 *   <li>A purchase would give a holding more shares than an {@code int} can count</li>
 * </ul>
 * 
 * <p>It enforces the business rule that all stock transactions must involve valid, positive
 * quantities of shares. A quantity with decimals never gets here: it cannot be read as an
 * {@code int}, so the web adapter rejects the request.</p>
 */
public class InvalidQuantityException extends DomainException {

    /**
     * Constructs a new InvalidQuantityException with the specified detail message.
     * 
     * @param message The detail message explaining why the quantity is invalid
     */
    public InvalidQuantityException(String message) {
        super(message);
    }
}