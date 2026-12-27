package io.github.alfredorueda.hexastock.shared.domain;

/**
 * InvalidAmountException indicates that a financial operation was attempted with an invalid monetary amount.
 * 
 * <p>In DDD terms, this is a domain exception: the domain objects throw it, not the
 * application services. This happens when:</p>
 * <ul>
 *   <li>A deposit or withdrawal is attempted with a non-positive amount</li>
 *   <li>A stock purchase or sale is attempted with a non-positive price</li>
 * </ul>
 * 
 * <p>It enforces the business rule that all financial transactions must involve valid, positive amounts.</p>
 */
public class InvalidAmountException extends DomainException {

    /**
     * Constructs a new InvalidAmountException with the specified detail message.
     * 
     * @param message The detail message explaining why the amount is invalid
     */
    public InvalidAmountException(String message) {
        super(message);
    }
}