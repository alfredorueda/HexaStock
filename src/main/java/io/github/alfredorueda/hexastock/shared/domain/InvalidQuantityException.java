package io.github.alfredorueda.hexastock.shared.domain;

/**
 * InvalidQuantityException indicates that a stock operation was attempted with an invalid quantity of shares.
 * 
 * <p>The domain throws it (the {@code ShareQuantity} value object and the {@code Portfolio}
 * and {@code Lot} entities) when an operation receives a zero or negative share quantity.</p>
 * 
 * <p>This exception is typically thrown when:</p>
 * <ul>
 *   <li>A stock purchase is attempted with a non-positive quantity</li>
 *   <li>A stock sale is attempted with a non-positive quantity</li>
 * </ul>
 * 
 * <p>It enforces the business rule that all stock transactions must involve valid, positive,
 * whole-number quantities of shares.</p>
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