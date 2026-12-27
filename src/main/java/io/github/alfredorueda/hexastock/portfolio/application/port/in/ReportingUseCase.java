package io.github.alfredorueda.hexastock.portfolio.application.port.in;

import io.github.alfredorueda.hexastock.portfolio.domain.reporting.HoldingPerformance;
import io.github.alfredorueda.hexastock.shared.domain.UserId;

import java.util.List;

public interface ReportingUseCase {

    List<HoldingPerformance> getHoldingsPerformance(UserId user, String portfolioId);

}