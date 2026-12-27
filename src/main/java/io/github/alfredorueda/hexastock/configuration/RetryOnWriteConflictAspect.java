package io.github.alfredorueda.hexastock.configuration;

import io.github.alfredorueda.hexastock.shared.application.RetryOnWriteConflict;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.core.annotation.Order;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.Duration;

/**
 * Runs a service method marked with {@link RetryOnWriteConflict} again when the
 * database reports a write conflict.
 *
 * <p>Retries wrap the whole service method, so each attempt reruns the complete
 * read-modify-write flow. {@code @Order(HIGHEST_PRECEDENCE)} puts this aspect
 * <em>outside</em> Spring's {@code @Transactional} interceptor, so every attempt
 * gets a brand-new transaction.</p>
 *
 * <p>With MySQL the services lock the portfolio row ({@code SELECT ... FOR UPDATE}),
 * so concurrent writes wait for each other instead of failing. A retry is only
 * needed for the rare cases where the database gives up on a lock: a deadlock or a
 * lock timeout. Spring reports both as a {@link PessimisticLockingFailureException}
 * (a deadlock, for example, arrives as its subclass {@code CannotAcquireLockException}).
 * This branch has no optimistic locking (no {@code @Version} field), so there is no
 * optimistic-lock failure to retry.</p>
 *
 * <p>It uses the retry support built into Spring Framework
 * ({@code org.springframework.core.retry}). A write conflict is retried when it is
 * thrown directly or as the cause of another exception. When all attempts fail,
 * the last exception is rethrown unchanged.</p>
 */
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RetryOnWriteConflictAspect {

    @Around("@annotation(io.github.alfredorueda.hexastock.shared.application.RetryOnWriteConflict)")
    public Object retry(ProceedingJoinPoint joinPoint) {
        int maxAttempts = Math.max(1, resolveRetryAnnotation(joinPoint).maxAttempts());

        RetryPolicy policy = RetryPolicy.builder()
                .maxRetries(maxAttempts - 1L)
                .delay(Duration.ofMillis(50))
                .includes(PessimisticLockingFailureException.class)
                .build();

        try {
            return new RetryTemplate(policy).execute(joinPoint::proceed);
        } catch (RetryException ex) {
            Throwable last = ex.getLastException();
            if (last instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (last instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException(
                    "RetryOnWriteConflict methods must not throw checked exceptions", last);
        }
    }

    private RetryOnWriteConflict resolveRetryAnnotation(ProceedingJoinPoint joinPoint) {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = AopUtils.getMostSpecificMethod(signature.getMethod(), joinPoint.getTarget().getClass());
        RetryOnWriteConflict annotation = AnnotationUtils.findAnnotation(method, RetryOnWriteConflict.class);
        if (annotation == null) {
            throw new IllegalStateException("Missing @RetryOnWriteConflict on advised method: " + method);
        }
        return annotation;
    }
}
