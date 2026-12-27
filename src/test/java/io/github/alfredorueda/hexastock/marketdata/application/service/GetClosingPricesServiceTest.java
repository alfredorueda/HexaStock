package io.github.alfredorueda.hexastock.marketdata.application.service;

import io.github.alfredorueda.hexastock.SpecificationRef;
import io.github.alfredorueda.hexastock.TestLevel;
import io.github.alfredorueda.hexastock.marketdata.application.port.out.ClosingPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.domain.ExternalApiException;
import io.github.alfredorueda.hexastock.marketdata.domain.InvalidPeriodException;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("fast")
@DisplayName("GetClosingPricesService")
class GetClosingPricesServiceTest {

    private static final Ticker AAPL = Ticker.of("AAPL");
    private static final LocalDate THURSDAY = LocalDate.of(2026, 1, 1);
    private static final LocalDate FRIDAY = THURSDAY.plusDays(1);
    private static final LocalDate SUNDAY = THURSDAY.plusDays(3);
    private static final LocalDate MONDAY = THURSDAY.plusDays(4);

    private static final Map<LocalDate, Price> CLOSES = Map.of(
            THURSDAY, Price.of("10.00"), FRIDAY, Price.of("11.00"), MONDAY, Price.of("12.00"));

    private final ClosingPriceProviderPort provider =
            (ticker, from, to) -> new TreeMap<>(new TreeMap<>(CLOSES).subMap(from, true, to, true));
    private final GetClosingPricesService service = new GetClosingPricesService(provider);

    @Test
    @DisplayName("A period that starts on a Sunday begins with the close of Friday")
    @SpecificationRef(value = "US-12.AC-2", level = TestLevel.DOMAIN, feature = "get-closing-prices.feature")
    void startsWithTheLastClose() {
        assertEquals(Map.of(FRIDAY, Price.of("11.00"), MONDAY, Price.of("12.00")),
                service.getClosingPrices(AAPL, SUNDAY, MONDAY));
    }

    @Test
    @DisplayName("A period that starts on a trading day begins with that day")
    @SpecificationRef(value = "US-12.AC-1", level = TestLevel.DOMAIN, feature = "get-closing-prices.feature")
    void startsOnTheDay() {
        assertEquals(FRIDAY, service.getClosingPrices(AAPL, FRIDAY, MONDAY).firstKey());
    }

    @Test
    @DisplayName("A provider that does not know the first price is an error, not a gap")
    @SpecificationRef(value = "US-12.AC-5", level = TestLevel.DOMAIN, feature = "get-closing-prices.feature")
    void unknownStart() {
        LocalDate before = THURSDAY.minusDays(1);
        assertThrows(ExternalApiException.class, () -> service.getClosingPrices(AAPL, before, MONDAY));
    }

    @Test
    @DisplayName("The period must have an order and a reasonable length")
    @SpecificationRef(value = "US-12.AC-3", level = TestLevel.DOMAIN, feature = "get-closing-prices.feature")
    void invalidPeriods() {
        assertThrows(InvalidPeriodException.class, () -> service.getClosingPrices(AAPL, MONDAY, FRIDAY));
        LocalDate longAgo = MONDAY.minusYears(GetClosingPricesService.MAX_YEARS);
        assertThrows(InvalidPeriodException.class, () -> service.getClosingPrices(AAPL, longAgo, MONDAY));
    }
}
