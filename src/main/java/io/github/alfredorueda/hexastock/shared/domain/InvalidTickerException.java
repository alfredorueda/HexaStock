package io.github.alfredorueda.hexastock.shared.domain;

/**
 * Thrown when a ticker symbol is not 1 to 5 capital letters. Whether a company with that
 * symbol exists is not checked here.
 */
public class InvalidTickerException extends DomainException {
    public InvalidTickerException(String message) {
        super(message);
    }
}
