/**
 * The Portfolio aggregate.
 *
 * <p>{@link Portfolio} is the aggregate root. It owns the cash balance and the
 * {@link Holding} entities, and each holding owns its {@link Lot} entities.
 * Together they protect the portfolio's rules: enough cash to buy or withdraw,
 * enough shares to sell, and lots sold in FIFO order. The ids,
 * {@link SellResult} and the exceptions in this package belong to the same
 * aggregate.</p>
 *
 * <p>Two sub-packages sit beside it:</p>
 * <ul>
 *   <li>{@code transaction} is a second aggregate. A transaction records a
 *       deposit, withdrawal, purchase or sale that has happened, and never
 *       changes afterwards. It points to its portfolio only by
 *       {@link PortfolioId}, never by object reference, so loading one
 *       aggregate never loads the other.</li>
 *   <li>{@code reporting} has two domain services, which change nothing.
 *       {@code HoldingPerformanceCalculator} reads both aggregates, a portfolio
 *       and its transactions, and returns one {@code HoldingPerformance} per
 *       ticker. {@code ValueHistoryCalculator} reads the transactions and
 *       returns one {@code ClosingValue} per day.</li>
 * </ul>
 *
 * <p>All three packages are plain Java. ArchUnit rule 1 checks every
 * {@code ..domain..} package, so the sub-packages follow the same rule.</p>
 */
package io.github.alfredorueda.hexastock.portfolio.domain;
