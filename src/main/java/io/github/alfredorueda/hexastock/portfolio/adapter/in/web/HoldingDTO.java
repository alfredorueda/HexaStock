package io.github.alfredorueda.hexastock.portfolio.adapter.in.web;

import java.math.BigDecimal;

public record HoldingDTO(String ticker, BigDecimal quantity, BigDecimal remaining, BigDecimal averagePurchasePrice, BigDecimal currentPrice, BigDecimal unrealizedGain, BigDecimal realizedGain) {}

