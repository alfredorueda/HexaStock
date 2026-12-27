package io.github.alfredorueda.hexastock.portfolio.domain;

import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes the performance of each stock of a portfolio from its transaction history,
 * its remaining lots and a map of current prices.
 *
 * <p>A plain domain class: no Spring, no database. {@code ReportingService} loads the
 * data and fetches the prices, then calls this class to do the arithmetic.</p>
 *
 * <p>A single pass over the transactions builds one accumulator per ticker, in the
 * order the tickers first appear. With T transactions, K tickers and L lots the work
 * is roughly O(T + K + L).</p>
 *
 * <p>Average purchase price is divided at scale 2 with HALF_UP. A ticker missing from
 * the price map gets a current price and an unrealised gain of zero.</p>
 */
public class HoldingPerformanceCalculator {

    /** Decimal scale used for all monetary BigDecimal results. */
    static final int SCALE = 2;

    /** Rounding mode for ties away from zero; distinct from HALF_EVEN. */
    static final RoundingMode ROUNDING = RoundingMode.HALF_UP;

    /**
     * Running totals for one ticker while the transactions are read.
     */
    static final class TickerAccumulator {
        /** Total number of shares ever purchased (BUY side only). */
        BigDecimal totalBoughtQty = BigDecimal.ZERO;

        /** Total cost of all purchased shares (quantity × unitPrice, BUY side). */
        BigDecimal totalBoughtCost = BigDecimal.ZERO;

        /** Sum of profit recorded on every SALE transaction. */
        BigDecimal realizedGain = BigDecimal.ZERO;

        /** Computes average purchase price = totalCost / totalQty, safely. */
        BigDecimal averagePurchasePrice() {
            if (totalBoughtQty.signum() == 0) return BigDecimal.ZERO.setScale(SCALE, ROUNDING);
            return totalBoughtCost.divide(totalBoughtQty, SCALE, ROUNDING);
        }
    }

    /**
     * Calculates the performance of every ticker that appears in the transactions.
     *
     * @param portfolio     the portfolio, for the remaining shares and unrealised gain
     * @param transactions  the full history, read once; deposits and withdrawals are skipped
     * @param currentPrices current market prices by ticker
     * @return one {@link HoldingPerformance} per ticker with at least one stock transaction
     */
    public List<HoldingPerformance> getHoldingsPerformance(Portfolio portfolio,
                                                           List<Transaction> transactions,
                                                           Map<Ticker, Price> currentPrices) {

        // 1. Single-pass aggregation — O(T)
        var accumulators = new LinkedHashMap<Ticker, TickerAccumulator>();

        for (var tx : transactions) {
            // Skip non-stock transactions (deposits, withdrawals have null ticker)
            if (tx.getTicker() == null) continue;

            var acc = accumulators.computeIfAbsent(tx.getTicker(), k -> new TickerAccumulator());

            switch (tx.getType()) {
                case PURCHASE -> {
                    var qty = BigDecimal.valueOf(tx.getQuantity().value());
                    acc.totalBoughtQty = acc.totalBoughtQty.add(qty);
                    acc.totalBoughtCost = acc.totalBoughtCost.add(
                            tx.getUnitPrice().value().multiply(qty));
                }
                case SALE -> acc.realizedGain = acc.realizedGain.add(
                        tx.getProfit().amount());

                // Deposits and withdrawals were skipped above (no ticker),
                // but the switch must cover every type.
                case DEPOSIT, WITHDRAWAL -> { /* no-op for stock metrics */ }
            }
        }

        // 2. Build immutable result list
        var results = new ArrayList<HoldingPerformance>(accumulators.size());

        for (var entry : accumulators.entrySet()) {
            var ticker = entry.getKey();
            var acc = entry.getValue();

            var holding = portfolio.getHolding(ticker);
            var remaining = BigDecimal.valueOf(holding.getTotalShares().value());

            // A caller may supply a map without this ticker; provider failures propagate upstream.
            var price = currentPrices.get(ticker);
            var currentPrice = (price != null)
                    ? price.value()
                    : BigDecimal.ZERO.setScale(SCALE, ROUNDING);

            var unrealizedGain = (price != null)
                    ? holding.getUnrealizedGain(price).amount()
                    : BigDecimal.ZERO.setScale(SCALE, ROUNDING);

            results.add(new HoldingPerformance(
                    ticker.value(),
                    acc.totalBoughtQty,
                    remaining,
                    acc.averagePurchasePrice(),
                    currentPrice,
                    unrealizedGain,
                    acc.realizedGain.setScale(SCALE, ROUNDING)
            ));
        }

        return List.copyOf(results);
    }
}
