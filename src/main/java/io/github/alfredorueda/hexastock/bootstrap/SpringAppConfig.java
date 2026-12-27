package io.github.alfredorueda.hexastock.bootstrap;

import io.github.alfredorueda.hexastock.identity.application.port.in.RegistrationUseCase;
import io.github.alfredorueda.hexastock.identity.application.port.in.SessionUseCase;
import io.github.alfredorueda.hexastock.identity.application.port.out.AccessTokenPort;
import io.github.alfredorueda.hexastock.identity.application.port.out.PasswordHasherPort;
import io.github.alfredorueda.hexastock.identity.application.port.out.RefreshSecretPort;
import io.github.alfredorueda.hexastock.identity.application.port.out.SessionPort;
import io.github.alfredorueda.hexastock.identity.application.port.out.UserPort;
import io.github.alfredorueda.hexastock.identity.application.service.RegistrationService;
import io.github.alfredorueda.hexastock.identity.application.service.SessionService;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetClosingPricesUseCase;
import io.github.alfredorueda.hexastock.marketdata.application.port.in.GetStockPriceUseCase;
import io.github.alfredorueda.hexastock.marketdata.application.port.out.ClosingPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.application.port.out.StockPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.application.service.GetClosingPricesService;
import io.github.alfredorueda.hexastock.marketdata.application.service.GetStockPriceService;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.CashManagementUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioLifecycleUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.PortfolioStockOperationsUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.ReportingUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.TransactionUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.in.ValueHistoryUseCase;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.PortfolioPort;
import io.github.alfredorueda.hexastock.portfolio.application.port.out.TransactionPort;
import io.github.alfredorueda.hexastock.portfolio.application.service.CashManagementService;
import io.github.alfredorueda.hexastock.portfolio.application.service.PortfolioLifecycleService;
import io.github.alfredorueda.hexastock.portfolio.application.service.PortfolioStockOperationsService;
import io.github.alfredorueda.hexastock.portfolio.application.service.ReportingService;
import io.github.alfredorueda.hexastock.portfolio.application.service.TransactionService;
import io.github.alfredorueda.hexastock.portfolio.application.service.ValueHistoryService;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.HoldingPerformanceCalculator;
import io.github.alfredorueda.hexastock.portfolio.domain.reporting.ValueHistoryCalculator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;

/**
 * Composition root of HexaStock.
 *
 * <p>Creates the application services of every feature as Spring beans and
 * connects them to their ports. The services themselves carry no Spring
 * annotations; only this bootstrap package knows how the features are wired
 * together. For example, portfolio services receive the market-data
 * {@link GetStockPriceUseCase} here.</p>
 *
 * @author Francisco José Nebrera Rodríguez
 */
@Configuration
@EnableCaching
public class SpringAppConfig {

  private final TransactionPort transactionPort;
  private final StockPriceProviderPort stockPriceProviderPort;
  private final PortfolioPort portfolioPort;

  public SpringAppConfig(TransactionPort transactionPort,
                         StockPriceProviderPort stockPriceProviderPort,
                         PortfolioPort portfolioPort) {
    this.transactionPort = transactionPort;
    this.stockPriceProviderPort = stockPriceProviderPort;
    this.portfolioPort = portfolioPort;
  }

  @Bean
  HoldingPerformanceCalculator holdingPerformanceCalculator() {
    return new HoldingPerformanceCalculator();
  }

  @Bean
  ReportingUseCase getReportingUseCase() {
    return new ReportingService(transactionPort, getStockPriceUseCase(), portfolioPort, holdingPerformanceCalculator());
  }

  @Bean
  GetStockPriceUseCase getStockPriceUseCase() {
    return new GetStockPriceService(stockPriceProviderPort);
  }

  @Bean
  GetClosingPricesUseCase getClosingPricesUseCase(ClosingPriceProviderPort closingPriceProviderPort) {
    return new GetClosingPricesService(closingPriceProviderPort);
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
    return new PortfolioStockOperationsService(portfolioPort, getStockPriceUseCase(), transactionPort);
  }

  @Bean
  TransactionUseCase getTransactionUseCase() {
    return new TransactionService(portfolioPort, transactionPort);
  }

  @Bean
  ValueHistoryUseCase getValueHistoryUseCase(GetClosingPricesUseCase getClosingPricesUseCase) {
    // Transactions carry the local date and time of the server, so its zone says when a day ends.
    // The demonstration market closes at 21:00 UTC. In a zone ahead of UTC+3, "yesterday" is worth
    // what it was one close earlier until that hour has passed.
    return new ValueHistoryService(portfolioPort, transactionPort, getClosingPricesUseCase,
            new ValueHistoryCalculator(), Clock.systemDefaultZone());
  }

  @Bean
  static Clock clock() { // static, so that an adapter that this class needs can ask for the clock too
    return Clock.systemUTC();
  }

  @Bean
  RegistrationUseCase getRegistrationUseCase(UserPort userPort, PasswordHasherPort passwordHasherPort, Clock clock) {
    return new RegistrationService(userPort, passwordHasherPort, clock);
  }

  @Bean
  SessionUseCase getSessionUseCase(UserPort userPort, SessionPort sessionPort, PasswordHasherPort passwordHasherPort,
                                   AccessTokenPort accessTokenPort, RefreshSecretPort refreshSecretPort, Clock clock,
                                   @Value("${hexastock.security.session-lifetime}") Duration sessionLifetime) {
    return new SessionService(userPort, sessionPort, passwordHasherPort, accessTokenPort, refreshSecretPort,
            clock, sessionLifetime);
  }
}