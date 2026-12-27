package io.github.alfredorueda.hexastock.marketdata.domain;

/**
 * The active price provider only knows current prices, so nothing that needs past ones can be answered.
 * Unlike {@link ExternalApiException}, trying again later does not help.
 */
public class PriceHistoryUnavailableException extends RuntimeException {
    public PriceHistoryUnavailableException() {
        super("The active price provider has no past prices");
    }
}
