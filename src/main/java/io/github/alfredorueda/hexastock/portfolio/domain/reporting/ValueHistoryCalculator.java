package io.github.alfredorueda.hexastock.portfolio.domain.reporting;

import io.github.alfredorueda.hexastock.portfolio.domain.transaction.DepositTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.PurchaseTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.SaleTransaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.Transaction;
import io.github.alfredorueda.hexastock.portfolio.domain.transaction.WithdrawalTransaction;
import io.github.alfredorueda.hexastock.shared.domain.Money;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Works out what a portfolio was worth at the end of every day, from its transactions.
 *
 * <p>The transactions say how much cash and how many shares there were on any day, so only
 * the closing prices come from outside. Nothing has to be stored day by day.</p>
 */
public class ValueHistoryCalculator {

    /**
     * Calculates one value for every calendar day, from the first transaction to {@code lastDay}.
     *
     * @param transactions  the whole history of the portfolio, in any order
     * @param closingPrices the closing prices of every stock that was held. A day without
     *                      one, such as a Sunday, uses the last close before it
     * @param lastDay       last day to value, included
     * @return the values by day, oldest first; empty if the history starts after {@code lastDay}
     */
    public List<ClosingValue> closingValues(List<Transaction> transactions,
                                            Map<Ticker, NavigableMap<LocalDate, Price>> closingPrices,
                                            LocalDate lastDay) {
        if (transactions.isEmpty()) {
            return List.of();
        }
        TreeMap<LocalDate, List<Transaction>> byDay = transactions.stream().collect(
                Collectors.groupingBy(tx -> tx.createdAt().toLocalDate(), TreeMap::new, Collectors.toList()));

        var position = new Position();
        var values = new ArrayList<ClosingValue>();
        for (LocalDate day = byDay.firstKey(); !day.isAfter(lastDay); day = day.plusDays(1)) {
            byDay.getOrDefault(day, List.of()).forEach(position::apply);
            values.add(new ClosingValue(day, position.valueOn(day, closingPrices), position.netDeposits));
        }
        return List.copyOf(values);
    }

    /** The cash and the shares after the transactions applied so far. */
    private static final class Position {
        private Money cash = Money.ZERO;
        private Money netDeposits = Money.ZERO;
        private final Map<Ticker, Integer> shares = new HashMap<>();

        void apply(Transaction transaction) {
            switch (transaction) {
                case DepositTransaction deposit -> {
                    cash = cash.add(deposit.totalAmount());
                    netDeposits = netDeposits.add(deposit.totalAmount());
                }
                case WithdrawalTransaction withdrawal -> {
                    cash = cash.subtract(withdrawal.totalAmount());
                    netDeposits = netDeposits.subtract(withdrawal.totalAmount());
                }
                case PurchaseTransaction purchase -> {
                    cash = cash.subtract(purchase.totalAmount());
                    shares.merge(purchase.ticker(), purchase.quantity().value(), Integer::sum);
                }
                case SaleTransaction sale -> {
                    cash = cash.add(sale.totalAmount());
                    shares.merge(sale.ticker(), -sale.quantity().value(), Integer::sum);
                }
            }
        }

        Money valueOn(LocalDate day, Map<Ticker, NavigableMap<LocalDate, Price>> closingPrices) {
            Money value = cash;
            for (var held : shares.entrySet()) {
                if (held.getValue() != 0) {
                    Price price = closingPrices.get(held.getKey()).floorEntry(day).getValue();
                    value = value.add(price.toMoney().multiply(held.getValue()));
                }
            }
            return value;
        }
    }
}
