package io.github.alfredorueda.hexastock.marketdata.adapter.out.provider;

import io.github.alfredorueda.hexastock.marketdata.application.port.out.ClosingPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.application.port.out.StockPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.NavigableMap;
import java.util.SplittableRandom;
import java.util.TreeMap;

/**
 * A demonstration market whose prices move like real ones, for showing the front end.
 *
 * <p>{@link MockFinhubStockPriceAdapter} returns an unrelated random price on every call,
 * so the gain of a holding jumps by hundreds of dollars between two refreshes. Here the
 * price is a <strong>function of the ticker and the instant</strong>: two requests at the
 * same moment always agree and a restart changes nothing. For the same reason this market
 * knows its past, so it can say how it closed on any day.</p>
 *
 * <p>Each ticker wanders around a level of its own. Movements of months, days and minutes
 * are added up: over a year a price can change by a third, and between two refreshes by a
 * few cents. The levels are invented round numbers, <strong>not real quotes</strong>.</p>
 */
@Component
@Profile("demomarket")
public class DemoMarketStockPriceAdapter implements StockPriceProviderPort, ClosingPriceProviderPort {

    /** A movement: how long it takes to change course, and how far it moves the price (0.10 is about 10 %). */
    private record Movement(Duration length, double size) {
    }

    private static final Movement[] MOVEMENTS = {
            new Movement(Duration.ofDays(120), 0.18),
            new Movement(Duration.ofDays(35), 0.08),
            new Movement(Duration.ofDays(9), 0.03),
            new Movement(Duration.ofDays(2), 0.015),
            new Movement(Duration.ofMinutes(20), 0.004),
            new Movement(Duration.ofMinutes(2), 0.001)
    };

    /** Prices also grow a little, about 8 % a year counted from this day. */
    private static final double YEARLY_GROWTH = 0.08;
    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    private static final LocalTime CLOSING_TIME_UTC = LocalTime.of(21, 0);

    private static final Map<String, Double> LEVELS = Map.ofEntries(
            Map.entry("AAPL", 230.0),
            Map.entry("ADBE", 340.0),
            Map.entry("AMZN", 210.0),
            Map.entry("F", 10.0),
            Map.entry("GOOGL", 180.0),
            Map.entry("KO", 70.0),
            Map.entry("META", 600.0),
            Map.entry("MSFT", 440.0),
            Map.entry("NVDA", 150.0),
            Map.entry("TSLA", 320.0)
    );

    private final Clock clock;

    public DemoMarketStockPriceAdapter() {
        this(Clock.systemUTC());
    }

    DemoMarketStockPriceAdapter(Clock clock) {
        this.clock = clock;
    }

    @Override
    public StockPrice fetchStockPrice(Ticker ticker) {
        Instant now = clock.instant();
        return new StockPrice(ticker, Price.of(priceAt(ticker.value(), now)), now);
    }

    /** From Monday to Friday; this market has no holidays. */
    @Override
    public NavigableMap<LocalDate, Price> fetchClosingPrices(Ticker ticker, LocalDate from, LocalDate to) {
        var closes = new TreeMap<LocalDate, Price>();
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            Instant close = day.atTime(CLOSING_TIME_UTC).toInstant(ZoneOffset.UTC);
            if (close.isAfter(clock.instant())) {
                break;
            }
            if (day.getDayOfWeek().compareTo(DayOfWeek.FRIDAY) <= 0) {
                closes.put(day, Price.of(priceAt(ticker.value(), close)));
            }
        }
        return closes;
    }

    private static double priceAt(String ticker, Instant instant) {
        double seconds = Duration.between(START, instant).toMillis() / 1000.0;
        double change = YEARLY_GROWTH * seconds / Duration.ofDays(365).toSeconds();
        for (int i = 0; i < MOVEMENTS.length; i++) {
            double position = seconds / MOVEMENTS[i].length().toSeconds();
            change += MOVEMENTS[i].size() * wander(ticker.hashCode() * 31L + i, position);
        }
        return levelOf(ticker) * Math.exp(change);
    }

    /**
     * A smooth line through random heights between -1 and 1, one at each whole position. The
     * height depends only on the line and the position, so the same line always comes out.
     */
    private static double wander(long line, double position) {
        long before = (long) Math.floor(position);
        double way = position - before;
        double eased = way * way * (3 - 2 * way);
        return height(line, before) * (1 - eased) + height(line, before + 1) * eased;
    }

    private static double height(long line, long position) {
        return new SplittableRandom(line * 1_000_003L + position).nextDouble(-1, 1);
    }

    /** Known tickers have a level of their own; any other gets one between $20 and $400. */
    private static double levelOf(String ticker) {
        return LEVELS.getOrDefault(ticker, 20.0 + Math.floorMod(ticker.hashCode(), 381));
    }
}
