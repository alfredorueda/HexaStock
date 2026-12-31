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
 * MongoDB write conflicts become Spring concurrency failures. An unknown commit outcome
 * is never a reason to run the business operation again.</p>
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
                .predicate(failure -> classify(failure) != Recovery.STOP)
                .build();

        try {
            return new RetryTemplate(policy).execute(joinPoint::proceed);
        } catch (RetryException ex) {
            Throwable last = ex.getLastException();
            if (classify(last) == Recovery.MONGO_WRITE_CONFLICT) {
                throw new ConcurrencyFailureException("MongoDB write conflict", last);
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

    private enum Recovery { STOP, RETRY_TRANSACTION, MONGO_WRITE_CONFLICT }

    private static Recovery classify(Throwable failure) {
        boolean retry = false;
        boolean writeConflict = false;
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof MongoException mongo) {
                // Even if a wrapper suggests retry, the original transaction may have committed.
                if (mongo.hasErrorLabel(MongoException.UNKNOWN_TRANSACTION_COMMIT_RESULT_LABEL)) {
                    return Recovery.STOP;
                }
                writeConflict |= mongo.getCode() == 112;
                retry |= mongo.hasErrorLabel(MongoException.TRANSIENT_TRANSACTION_ERROR_LABEL);
            }
            retry |= cause instanceof ConcurrencyFailureException;
        }
        if (writeConflict) {
            return Recovery.MONGO_WRITE_CONFLICT;
        }
        return retry ? Recovery.RETRY_TRANSACTION : Recovery.STOP;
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
