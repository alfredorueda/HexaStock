package cat.gencat.agaur.hexastock.portfolio.application.service;

import cat.gencat.agaur.hexastock.shared.application.RetryOnWriteConflict;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("fast")
@DisplayName("Use cases that change a portfolio")
class RetriedUseCasesTest {

    @Test
    @DisplayName("each one asks for a retry after a write conflict")
    void everyChangeOfAPortfolioIsRetried() {
        assertEquals(Set.of("deposit", "withdraw"), retriedMethodsOf(CashManagementService.class));
        assertEquals(Set.of("buyStock", "sellStock"), retriedMethodsOf(PortfolioStockOperationsService.class));
    }

    private static Set<String> retriedMethodsOf(Class<?> service) {
        return Arrays.stream(service.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(RetryOnWriteConflict.class))
                .map(Method::getName)
                .collect(Collectors.toSet());
    }
}
