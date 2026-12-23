package cat.gencat.agaur.hexastock.marketdata.adapter.out.provider;

import cat.gencat.agaur.hexastock.marketdata.application.port.out.StockPriceProviderPort;
import cat.gencat.agaur.hexastock.marketdata.domain.StockPrice;
import cat.gencat.agaur.hexastock.shared.domain.Price;
import cat.gencat.agaur.hexastock.shared.domain.Ticker;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;

/**
 * A demonstration market whose prices move smoothly, for showing the front end.
 *
 * <p>{@link MockFinhubStockPriceAdapter} returns an unrelated random price on every call,
 * so the gain of a holding jumps by hundreds of dollars between two refreshes. Here the
 * price is a <strong>function of the ticker and the clock</strong>: two requests at the
 * same instant always agree, a restart changes nothing, and between two refreshes the
 * price moves by a small amount, up or down.</p>
 *
 * <p>Each ticker oscillates around a fixed level with three waves of different length.
 * The levels are invented round numbers, <strong>not real quotes</strong>.</p>
 */
@Component
@Profile("demomarket")
public class DemoMarketStockPriceAdapter implements StockPriceProviderPort {

    /** A wave: how long it takes to repeat, and how far it moves the price from its level. */
    private record Wave(double periodSeconds, double amplitude) {
    }

    private static final Wave[] WAVES = {
            new Wave(900, 0.12),
            new Wave(200, 0.04),
            new Wave(60, 0.005)
    };

    private static final Map<String, Double> LEVELS = Map.ofEntries(
            Map.entry("AAPL", 230.0),
            Map.entry("AMZN", 210.0),
            Map.entry("F", 10.0),
            Map.entry("GOOGL", 180.0),
            Map.entry("KO", 70.0),
            Map.entry("MCD", 260.0),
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

    private static double priceAt(String ticker, Instant instant) {
        double seconds = instant.toEpochMilli() / 1000.0;
        int seed = ticker.hashCode();
        double movement = 0;
        for (int i = 0; i < WAVES.length; i++) {
            // The phase depends on the ticker, so the stocks do not move together.
            double phase = Math.floorMod(seed * 31 + i * 7919, 360) / 360.0;
            movement += WAVES[i].amplitude() * Math.sin(2 * Math.PI * (seconds / WAVES[i].periodSeconds() + phase));
        }
        return levelOf(ticker, seed) * Math.exp(movement);
    }

    /** Known tickers have a level of their own; any other gets one between $20 and $400. */
    private static double levelOf(String ticker, int seed) {
        return LEVELS.getOrDefault(ticker, 20.0 + Math.floorMod(seed, 381));
    }
}
