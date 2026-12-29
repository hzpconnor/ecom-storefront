package com.xinxi.ecom.shopbff.downstream;

import com.xinxi.ecom.commons.web.ApiException;
import com.xinxi.ecom.commons.web.DownstreamException;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;

/**
 * Runs a downstream call inside a Resilience4j circuit breaker and translates the outcome.
 *
 * <ul>
 *   <li>A 4xx answer of the downstream service is passed through with its own status and code.</li>
 *   <li>A 5xx answer keeps the {@link DownstreamException} and is rendered as
 *       {@code DOWNSTREAM_UNAVAILABLE} by the common exception handler.</li>
 *   <li>A transport failure, a timeout or an open circuit becomes 503
 *       {@code DOWNSTREAM_UNAVAILABLE}.</li>
 * </ul>
 *
 * <p>The circuit breaker executes the call on another thread, so the security context, the request
 * attributes and the logging context of the caller are restored inside the call.
 */
@Component
public class Downstream {

    private static final Logger log = LoggerFactory.getLogger(Downstream.class);

    private final CircuitBreakerFactory circuitBreakerFactory;

    public Downstream(CircuitBreakerFactory circuitBreakerFactory) {
        this.circuitBreakerFactory = circuitBreakerFactory;
    }

    public <T> T call(String clientId, Supplier<T> call) {
        SecurityContext securityContext = SecurityContextHolder.getContext();
        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        Map<String, String> loggingContext = MDC.getCopyOfContextMap();
        CircuitBreaker circuitBreaker = circuitBreakerFactory.create(clientId);
        try {
            return circuitBreaker.run(() -> withCallerContext(securityContext, requestAttributes, loggingContext, call));
        } catch (RuntimeException e) {
            throw translate(clientId, e);
        }
    }

    private static <T> T withCallerContext(SecurityContext securityContext, RequestAttributes requestAttributes,
            Map<String, String> loggingContext, Supplier<T> call) {
        SecurityContext previousSecurityContext = SecurityContextHolder.getContext();
        RequestAttributes previousRequestAttributes = RequestContextHolder.getRequestAttributes();
        Map<String, String> previousLoggingContext = MDC.getCopyOfContextMap();
        try {
            SecurityContextHolder.setContext(securityContext);
            if (requestAttributes != null) {
                RequestContextHolder.setRequestAttributes(requestAttributes);
            }
            if (loggingContext != null) {
                MDC.setContextMap(loggingContext);
            } else {
                MDC.clear();
            }
            return call.get();
        } catch (DownstreamException e) {
            if (e.status().is4xxClientError()) {
                // Business answer of the downstream service: it must not open the circuit.
                throw new ApiException(e.status(), e.code(), e.title(), e.getMessage());
            }
            throw e;
        } finally {
            SecurityContextHolder.setContext(previousSecurityContext);
            if (previousRequestAttributes != null) {
                RequestContextHolder.setRequestAttributes(previousRequestAttributes);
            } else {
                RequestContextHolder.resetRequestAttributes();
            }
            if (previousLoggingContext != null) {
                MDC.setContextMap(previousLoggingContext);
            } else {
                MDC.clear();
            }
        }
    }

    private static RuntimeException translate(String clientId, RuntimeException exception) {
        Throwable cause = unwrap(exception);
        if (cause instanceof ApiException apiException) {
            return apiException;
        }
        if (cause instanceof DownstreamException downstreamException) {
            if (downstreamException.status().is4xxClientError()) {
                return new ApiException(downstreamException.status(), downstreamException.code(),
                        downstreamException.title(), downstreamException.getMessage());
            }
            return downstreamException;
        }
        log.warn("Downstream call to {} failed: {}", clientId, cause.toString());
        return ApiException.serviceUnavailable("Downstream service " + clientId + " is unavailable");
    }

    /**
     * The circuit breaker wraps a failure of the call into its own exception; the meaningful
     * exception is the first {@link ApiException} or {@link DownstreamException} of the cause chain.
     */
    private static Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ApiException || current instanceof DownstreamException) {
                return current;
            }
            current = current.getCause();
        }
        return throwable;
    }
}
