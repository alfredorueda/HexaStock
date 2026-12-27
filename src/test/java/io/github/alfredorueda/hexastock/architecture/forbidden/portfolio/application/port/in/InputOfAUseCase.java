package io.github.alfredorueda.hexastock.architecture.forbidden.portfolio.application.port.in;

/** Follows rule 14: this record is data for a use case, so its methods do not need a user. */
public record InputOfAUseCase(String portfolioId) {
}
