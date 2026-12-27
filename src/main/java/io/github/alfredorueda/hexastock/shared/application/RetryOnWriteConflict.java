package io.github.alfredorueda.hexastock.shared.application;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a service method that must run again, from the start, when the database
 * reports a concurrent write conflict.
 *
 * <p>The whole unit of work is repeated (read the portfolio, apply the business rule,
 * write), because retrying only the final write would reuse stale data. The retry
 * itself lives in {@code configuration.RetryOnWriteConflictAspect}.</p>
 *
 * <p><strong>Together with {@code @Transactional}.</strong> Each attempt must run in a
 * <em>new</em> transaction: once a transaction has hit a conflict it can only roll
 * back. So the retry must wrap the transaction, never the other way round:</p>
 *
 * <pre>
 * retry → begin transaction → service method → rollback → retry → begin new transaction → ...
 * </pre>
 *
 * <p>The aspect has the highest precedence, so Spring places it outside the
 * transaction interceptor. Usage in a service:</p>
 * <pre>{@code
 * @Transactional
 * @RetryOnWriteConflict
 * public void withdraw(String portfolioId, Money amount) {
 *     Portfolio portfolio = lockPortfolio(portfolioId);   // read
 *     portfolio.withdraw(amount);                         // business rule
 *     transactions.save(...);                             // write, may conflict
 * }
 * }</pre>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RetryOnWriteConflict {

    /**
     * Maximum number of attempts (initial attempt + retries).
     * Defaults to 3.
     */
    int maxAttempts() default 3;
}
