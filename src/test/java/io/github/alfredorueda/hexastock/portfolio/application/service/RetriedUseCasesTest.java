package io.github.alfredorueda.hexastock.portfolio.application.service;

import io.github.alfredorueda.hexastock.shared.application.RetryOnWriteConflict;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("fast")
@DisplayName("Use cases that change a portfolio")
class RetriedUseCasesTest {

    @Test
    @DisplayName("deposit, withdraw, buy and sell ask for a retry after a write conflict")
    void theFourChangesOfAPortfolioAreRetried() {
        assertThat(retriedMethodsOf(CashManagementService.class)).contains("deposit", "withdraw");
        assertThat(retriedMethodsOf(PortfolioStockOperationsService.class)).contains("buyStock", "sellStock");
    }

    private static Set<String> retriedMethodsOf(Class<?> service) {
        return Arrays.stream(service.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(RetryOnWriteConflict.class))
                .map(Method::getName)
                .collect(Collectors.toSet());
    }
}
