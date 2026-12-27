package io.github.alfredorueda.hexastock.portfolio.application.port.in;

import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.domain.PortfolioId;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.ClosingValue;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

import java.util.List;

/** Primary port that tells how the value of a portfolio has changed over time. */
public interface ValueHistoryUseCase {

    /**
     * Gives the value at the end of every day, from the first transaction to yesterday.
     *
     * <p>Today is not included because it has not closed. So the past never changes: buying
     * or selling now does not touch a single value of this list.</p>
     *
     * @return the values by day, oldest first; empty for a portfolio that started today
     * @throws PortfolioNotFoundException if the user has no such portfolio
     */
    List<ClosingValue> getValueHistory(UserId user, PortfolioId portfolioId);
}
