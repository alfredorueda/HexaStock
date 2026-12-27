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
 * Only the aggregate root changes the inside of the aggregate.
 *
 * <p>{@link Portfolio} is the only class that may open a {@link Holding} or buy and sell on it,
 * and only a holding may create or reduce a {@link Lot}. These methods are package-private,
 * so the compiler stops a service, a controller or an adapter from calling them.
 * This test keeps them that way: making one of them public again fails the build.</p>
 *
 * <p>Rebuilding a stored portfolio is guarded by ArchUnit rule 13 instead, because the
 * persistence adapters live in another package.</p>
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
