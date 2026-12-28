package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.portfolio.application.exception.PortfolioNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.domain.ConflictQuantityException;
import io.github.alfredorueda.hexastock.portfolio.domain.HoldingNotFoundException;
import io.github.alfredorueda.hexastock.portfolio.domain.InsufficientFundsException;
import io.github.alfredorueda.hexastock.portfolio.domain.InvalidPortfolioNameException;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Translates portfolio exceptions into RFC 7807 Problem Detail responses.
 *
 * <p>This class is part of the portfolio inbound web adapter. Each feature
 * translates its own exceptions; see also
 * {@link io.github.alfredorueda.hexastock.marketdata.adapter.in.web.MarketDataExceptionHandler}
 * and {@link io.github.alfredorueda.hexastock.shared.adapter.in.web.SharedExceptionHandler}.
 * Spring applies every {@code @ControllerAdvice} to all controllers, so a
 * portfolio error is translated the same way whichever controller raised it.</p>
 */
@ControllerAdvice
public class PortfolioExceptionHandler {

    @ExceptionHandler(PortfolioNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public ProblemDetail portfolioNotFoundExceptionHandler(PortfolioNotFoundException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        pd.setTitle("Portfolio Not Found");
        pd.setDetail(ex.getMessage());
        return pd;
    }

    @ExceptionHandler(InvalidPortfolioNameException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    public ProblemDetail invalidPortfolioNameExceptionHandler(InvalidPortfolioNameException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        pd.setTitle("Invalid Portfolio Name");
        pd.setDetail(ex.getMessage());
        return pd;
    }

    @ExceptionHandler(HoldingNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ResponseBody
    public ProblemDetail holdingNotFoundExceptionHandler(HoldingNotFoundException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.NOT_FOUND);
        pd.setTitle("Holding Not Found");
        pd.setDetail(ex.getMessage());
        return pd;
    }

    @ExceptionHandler(ConflictQuantityException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    @ResponseBody
    public ProblemDetail conflictQuantityExceptionHandler(ConflictQuantityException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        pd.setTitle("Conflict Quantity");
        pd.setDetail(ex.getMessage());
        return pd;
    }

    @ExceptionHandler(InsufficientFundsException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    @ResponseBody
    public ProblemDetail insufficientFundsExceptionHandler(InsufficientFundsException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        pd.setTitle("Insufficient Funds");
        pd.setDetail(ex.getMessage());
        return pd;
    }

    @ExceptionHandler(ConcurrencyFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    @ResponseBody
    public ProblemDetail concurrentEdit() {
        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.CONFLICT);
        problem.setTitle("Concurrent Update");
        problem.setDetail("Another update conflicted with this operation. Reload the portfolio and try again.");
        return problem;
    }
}
