package cat.gencat.agaur.hexastock.portfolio.domain;

import cat.gencat.agaur.hexastock.shared.domain.DomainException;

/** Thrown when a new portfolio has no name, or one that is too long. */
public class InvalidPortfolioNameException extends DomainException {
    public InvalidPortfolioNameException(String message) {
        super(message);
    }
}
