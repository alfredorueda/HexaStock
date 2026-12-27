package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import io.github.alfredorueda.hexastock.portfolio.domain.reporting.ClosingValue;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The value of a portfolio at the end of a day, and the money put in until then, in US dollars. */
public record ClosingValueDTO(LocalDate date, BigDecimal value, BigDecimal netDeposits) {

    static ClosingValueDTO from(ClosingValue closing) {
        return new ClosingValueDTO(closing.day(), closing.value().amount(), closing.netDeposits().amount());
    }
}
