package com.xinxi.ecom.shopbff.support;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xinxi.ecom.shopbff.downstream.Downstream;
import java.util.function.Supplier;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;

/**
 * Builds a {@link Downstream} whose circuit breaker simply runs the call on the calling thread, so
 * that unit tests can assert the translation of the outcome without the real breaker.
 */
public final class TestDownstream {

    private TestDownstream() {
    }

    public static Downstream passthrough() {
        CircuitBreakerFactory circuitBreakerFactory = mock(CircuitBreakerFactory.class);
        CircuitBreaker circuitBreaker = mock(CircuitBreaker.class);
        when(circuitBreakerFactory.create(anyString())).thenReturn(circuitBreaker);
        when(circuitBreaker.run(any())).thenAnswer(invocation ->
                ((Supplier<?>) invocation.getArgument(0)).get());
        return new Downstream(circuitBreakerFactory);
    }
}
