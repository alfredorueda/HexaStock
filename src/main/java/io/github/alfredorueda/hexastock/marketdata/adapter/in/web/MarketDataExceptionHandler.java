package io.github.alfredorueda.hexastock.marketdata.adapter.in.web;

import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.InvalidPeriodException;
import io.github.alfredorueda.hexastock.marketdata.domain.PriceHistoryUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Translates market-data exceptions into RFC 7807 Problem Detail responses.
 *
 * <p>A quote provider failure becomes {@code 503 Service Unavailable}, both
 * for {@code GET /api/stocks/{symbol}} and for portfolio operations that need
 * a current price, because Spring applies this advice to every controller.</p>
 */
@ControllerAdvice
public class MarketDataExceptionHandler {

    @ExceptionHandler(ExternalApiException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    @ResponseBody
    public ProblemDetail externalApiExceptionHandler(ExternalApiException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.SERVICE_UNAVAILABLE);
        pd.setTitle("External API Error");
        pd.setDetail(ex.getMessage());
        return pd;
    }

    /** 501 and not 503: this will not work until the application runs with another provider. */
    @ExceptionHandler(PriceHistoryUnavailableException.class)
    @ResponseStatus(HttpStatus.NOT_IMPLEMENTED)
    @ResponseBody
    public ProblemDetail priceHistoryUnavailableExceptionHandler(PriceHistoryUnavailableException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.NOT_IMPLEMENTED);
        pd.setTitle("Price History Unavailable");
        pd.setDetail(ex.getMessage());
        return pd;
    }

    @ExceptionHandler(InvalidPeriodException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ResponseBody
    public ProblemDetail invalidPeriodExceptionHandler(InvalidPeriodException ex) {
        ProblemDetail pd = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        pd.setTitle("Invalid Period");
        pd.setDetail(ex.getMessage());
        return pd;
    }
}
