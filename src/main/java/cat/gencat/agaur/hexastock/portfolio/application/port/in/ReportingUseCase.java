package cat.gencat.agaur.hexastock.portfolio.application.port.in;

import cat.gencat.agaur.hexastock.portfolio.domain.reporting.HoldingPerformance;

import java.util.List;

public interface ReportingUseCase {

    List<HoldingPerformance> getHoldingsPerformance(String portfolioId);

}