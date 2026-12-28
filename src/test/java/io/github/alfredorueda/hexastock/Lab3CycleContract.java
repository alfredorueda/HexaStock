package io.github.alfredorueda.hexastock;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Implement runCycles in your test class using your own service and recording fakes.
 * For NORMAL, set up active AAPL thresholds 150, 140 and 130 and inactive GOOGL.
 * For EMPTY, leave only inactive alerts. For SECOND_PRICE_FAILS, activate GOOGL too
 * and fail the whole quote batch. For DEACTIVATED, deactivate AAPL between queries.
 * Record calls and signals even when the expected price failure propagates.
 */
public interface Lab3CycleContract {
    enum Scenario { NORMAL, EMPTY, SECOND_PRICE_FAILS, DEACTIVATED }

    /** Sorted ticker names per batch, observed prices passed to the second query,
     * and thresholds sent to one recording channel. Keep duplicates. */
    record Trace(List<List<String>> batches, List<Integer> observedPrices, List<Integer> notifications) {}

    Trace runCycles(Scenario scenario, int observedPrice, int cycles);

    @ParameterizedTest
    @CsvSource({"151,0", "150,1", "145,1", "140,2", "130,3", "100,3"})
    default void boundaryAndFanOut(int price, int count) {
        Trace trace = runCycles(Scenario.NORMAL, price, 1);
        assertThat(trace.batches()).containsExactly(List.of("AAPL"));
        assertThat(trace.observedPrices()).containsExactly(price);
        assertThat(trace.notifications()).containsExactlyInAnyOrderElementsOf(List.of(150, 140, 130).subList(0, count));
    }

    @Test
    default void repeatedObservationStillFires() {
        Trace trace = runCycles(Scenario.NORMAL, 145, 2);
        assertThat(trace.batches()).containsExactly(List.of("AAPL"), List.of("AAPL"));
        assertThat(trace.notifications()).containsExactly(150, 150);
    }

    @Test
    default void inactiveListsNeedNoPrices() {
        Trace trace = runCycles(Scenario.EMPTY, 145, 1);
        assertThat(trace.batches()).isEmpty();
        assertThat(trace.observedPrices()).isEmpty();
        assertThat(trace.notifications()).isEmpty();
    }

    @Test
    default void failedBatchProducesNoPartialNotifications() {
        Trace trace = runCycles(Scenario.SECOND_PRICE_FAILS, 145, 1);
        assertThat(trace.batches()).containsExactly(List.of("AAPL", "GOOGL"));
        assertThat(trace.notifications()).isEmpty();
    }

    @Test
    default void activeStatusIsCheckedAgain() {
        Trace trace = runCycles(Scenario.DEACTIVATED, 145, 1);
        assertThat(trace.batches()).containsExactly(List.of("AAPL"));
        assertThat(trace.observedPrices()).containsExactly(145);
        assertThat(trace.notifications()).isEmpty();
    }
}
