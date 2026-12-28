package io.github.alfredorueda.hexastock.portfolio.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Business operations on holdings and lots stay inside the domain package.
 * The application calls {@link Portfolio} even though JPA manages all three entities.
 * JPA maps their fields, so it needs no public methods to buy, sell or reduce shares.
 */
@Tag("fast")
@DisplayName("Only the aggregate root changes holdings and lots")
class AggregateRootOnlyTest {

    @Test
    @DisplayName("Holding.create, buy and sell, and Lot.create and reduce, are package-private")
    void stateChangesInsideTheAggregateArePackagePrivate() {
        assertAll(
                () -> assertPackagePrivate(Holding.class, "create"),
                () -> assertPackagePrivate(Holding.class, "buy"),
                () -> assertPackagePrivate(Holding.class, "sell"),
                () -> assertPackagePrivate(Lot.class, "create"),
                () -> assertPackagePrivate(Lot.class, "reduce"));
    }

    private static void assertPackagePrivate(Class<?> type, String name) {
        List<Method> methods = Arrays.stream(type.getDeclaredMethods())
                .filter(method -> method.getName().equals(name))
                .toList();
        String label = type.getSimpleName() + "." + name;
        assertFalse(methods.isEmpty(), label + " no longer exists: update this test");
        for (Method method : methods) {
            int modifiers = method.getModifiers();
            assertTrue(!Modifier.isPublic(modifiers) && !Modifier.isProtected(modifiers) && !Modifier.isPrivate(modifiers),
                    label + " must be package-private, so that only the aggregate can call it");
        }
    }
}
