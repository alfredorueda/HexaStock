package cat.gencat.agaur.hexastock.bootstrap;

import cat.gencat.agaur.hexastock.marketdata.application.StockPriceService;
import cat.gencat.agaur.hexastock.portfolio.application.port.in.CashManagementUseCase;
import cat.gencat.agaur.hexastock.portfolio.application.port.in.PortfolioLifecycleUseCase;
import cat.gencat.agaur.hexastock.portfolio.application.port.in.PortfolioStockOperationsUseCase;
import cat.gencat.agaur.hexastock.portfolio.application.port.in.ReportingUseCase;
import cat.gencat.agaur.hexastock.portfolio.application.port.in.TransactionUseCase;
import cat.gencat.agaur.hexastock.portfolio.application.port.out.PortfolioPort;
import cat.gencat.agaur.hexastock.portfolio.application.port.out.TransactionPort;
import cat.gencat.agaur.hexastock.portfolio.application.service.CashManagementService;
import cat.gencat.agaur.hexastock.portfolio.application.service.PortfolioLifecycleService;
import cat.gencat.agaur.hexastock.portfolio.application.service.PortfolioStockOperationsService;
import cat.gencat.agaur.hexastock.portfolio.application.service.ReportingService;
import cat.gencat.agaur.hexastock.portfolio.application.service.TransactionService;
import cat.gencat.agaur.hexastock.portfolio.domain.HoldingPerformanceCalculator;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composition root of HexaStock.
 *
 * <p>Creates the application services of every feature as Spring beans and
 * connects them to their ports. The services themselves carry no Spring
 * annotations; only this bootstrap package knows how the features are wired
 * together. For example, portfolio services receive the market-data
 * {@link StockPriceService} here.</p>
 *
 * @author Francisco José Nebrera Rodríguez
 */
@Configuration
@EnableCaching
public class SpringAppConfig {

  private final TransactionPort transactionPort;
  private final StockPriceService stockPriceService;
  private final PortfolioPort portfolioPort;

  public SpringAppConfig(TransactionPort transactionPort,
                         StockPriceService stockPriceService,
                         PortfolioPort portfolioPort) {
    this.transactionPort = transactionPort;
    this.stockPriceService = stockPriceService;
    this.portfolioPort = portfolioPort;
  }

  @Bean
  HoldingPerformanceCalculator holdingPerformanceCalculator() {
    return new HoldingPerformanceCalculator();
  }

  @Bean
  ReportingUseCase getReportingUseCase() {
    return new ReportingService(transactionPort, stockPriceService, portfolioPort, holdingPerformanceCalculator());
  }

  @Bean
  PortfolioLifecycleUseCase getPortfolioLifecycleUseCase() {
    return new PortfolioLifecycleService(portfolioPort);
  }

  @Bean
  CashManagementUseCase getCashManagementUseCase() {
    return new CashManagementService(portfolioPort, transactionPort);
  }

  @Bean
  PortfolioStockOperationsUseCase getPortfolioStockOperationsUseCase() {
    return new PortfolioStockOperationsService(portfolioPort, stockPriceService, transactionPort);
  }

  @Bean
  TransactionUseCase getTransactionUseCase() {
    return new TransactionService(transactionPort);
  }
}