package cat.gencat.agaur.hexastock.portfolio.application.port.in;

import cat.gencat.agaur.hexastock.portfolio.domain.reporting.HoldingPerformance;
import cat.gencat.agaur.hexastock.shared.domain.UserId;

import java.util.List;

public interface ReportingUseCase {

    List<HoldingPerformance> getHoldingsPerformance(UserId user, String portfolioId);

}