package io.github.alfredorueda.hexastock.portfolio.domain.reporting;

import io.github.alfredorueda.hexastock.shared.domain.Money;

import java.time.LocalDate;

/**
 * What a portfolio was worth at the end of a day.
 *
 * @param value       cash plus shares at their closing price
 * @param netDeposits money put in until that day, minus the money taken out. The rest of
 *                    the value is gain; without this figure a deposit would look like one
 */
public record ClosingValue(LocalDate day, Money value, Money netDeposits) {
}
