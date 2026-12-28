package io.github.alfredorueda.hexastock.bootstrap;

import com.mongodb.MongoException;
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
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.Duration;

/**
 * Infrastructure-level implementation for {@link RetryOnWriteConflict}.
 *
 * <p>Retries are applied around the full use-case method, so each attempt reruns
 * the complete read-modify-write flow in a fresh transaction.</p>
 *
 * <p>It uses the retry support built into Spring Framework
 * ({@code org.springframework.core.retry}). A write conflict is retried when it is
 * thrown directly or as the cause of another exception. When all attempts fail,
 * MongoDB write conflicts become Spring concurrency failures. Other exceptions keep their type.</p>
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
                .includes(OptimisticLockingFailureException.class,
                        ConcurrencyFailureException.class,
                        MongoException.class)
                .build();

        try {
            return new RetryTemplate(policy).execute(joinPoint::proceed);
        } catch (RetryException ex) {
            Throwable last = ex.getLastException();
            // The driver can report WriteConflict directly or inside a transaction failure.
            for (Throwable cause = last; cause != null; cause = cause.getCause()) {
                if (cause instanceof MongoException mongo && mongo.getCode() == 112) {
                    throw new ConcurrencyFailureException("MongoDB write conflict", last);
                }
            }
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
