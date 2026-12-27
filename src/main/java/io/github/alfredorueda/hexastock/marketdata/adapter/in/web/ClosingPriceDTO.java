package io.github.alfredorueda.hexastock.marketdata.adapter.in.web;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The price of a stock, in US dollars, when the market closed on a day. */
public record ClosingPriceDTO(LocalDate date, BigDecimal price) {
}
