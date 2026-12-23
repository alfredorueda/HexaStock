package cat.gencat.agaur.hexastock.marketdata.domain;

import cat.gencat.agaur.hexastock.shared.domain.DomainException;

/** The first and last day do not make a period that can be asked for. */
public class InvalidPeriodException extends DomainException {
    public InvalidPeriodException(String message) {
        super(message);
    }
}
