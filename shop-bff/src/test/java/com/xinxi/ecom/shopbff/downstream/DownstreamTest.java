package com.xinxi.ecom.shopbff.downstream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xinxi.ecom.commons.web.ApiException;
import com.xinxi.ecom.commons.web.DownstreamException;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

class DownstreamTest {

    private CircuitBreaker circuitBreaker;
    private Downstream downstream;

    @BeforeEach
    @SuppressWarnings({"unchecked", "rawtypes"})
    void setUp() {
        CircuitBreakerFactory circuitBreakerFactory = mock(CircuitBreakerFactory.class);
        circuitBreaker = mock(CircuitBreaker.class);
        when(circuitBreakerFactory.create(anyString())).thenReturn(circuitBreaker);
        when(circuitBreaker.run(any())).thenAnswer(invocation -> ((Supplier<?>) invocation.getArgument(0)).get());
        downstream = new Downstream(circuitBreakerFactory);
    }

    @Test
    void returnsTheResultOfTheCall() {
        String result = downstream.call(DownstreamClients.PRODUCT, () -> "ok");

        assertThat(result).isEqualTo("ok");
    }

    @Test
    void passesAClientErrorOfTheDownstreamServiceThrough() {
        DownstreamException downstreamError = new DownstreamException(HttpStatus.NOT_FOUND, "PRODUCT_NOT_FOUND",
                "Not found", "Product does not exist", "product-service#getProduct");

        assertThatThrownBy(() -> downstream.call(DownstreamClients.PRODUCT, () -> {
            throw downstreamError;
        }))
                .isInstanceOf(ApiException.class)
                .satisfies(thrown -> {
                    ApiException apiException = (ApiException) thrown;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.NOT_FOUND);
                    assertThat(apiException.code()).isEqualTo("PRODUCT_NOT_FOUND");
                    assertThat(apiException.getMessage()).isEqualTo("Product does not exist");
                });
    }

    @Test
    void keepsAServerErrorOfTheDownstreamService() {
        DownstreamException downstreamError = new DownstreamException(HttpStatus.INTERNAL_SERVER_ERROR, "BOOM",
                "Boom", "Downstream exploded", "product-service#getProduct");

        assertThatThrownBy(() -> downstream.call(DownstreamClients.PRODUCT, () -> {
            throw downstreamError;
        })).isSameAs(downstreamError);
    }

    @Test
    void translatesATransportFailureIntoServiceUnavailable() {
        assertThatThrownBy(() -> downstream.call(DownstreamClients.PRODUCT, () -> {
            throw new IllegalStateException("connection refused");
        }))
                .isInstanceOf(ApiException.class)
                .satisfies(thrown -> {
                    ApiException apiException = (ApiException) thrown;
                    assertThat(apiException.status()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                    assertThat(apiException.code()).isEqualTo("DOWNSTREAM_UNAVAILABLE");
                });
    }

    @Test
    void unwrapsAnExceptionWrappedByTheCircuitBreaker() {
        DownstreamException downstreamError = new DownstreamException(HttpStatus.CONFLICT, "OUT_OF_STOCK",
                "Conflict", "Not enough stock", "order-service#createOrder");

        assertThatThrownBy(() -> downstream.call(DownstreamClients.ORDER, () -> {
            throw new RuntimeException(downstreamError);
        }))
                .isInstanceOf(ApiException.class)
                .satisfies(thrown -> assertThat(((ApiException) thrown).code()).isEqualTo("OUT_OF_STOCK"));
    }

    @Test
    void keepsAnApiExceptionOfTheCaller() {
        ApiException unauthorized = ApiException.unauthorized("The session is no longer authorized");

        assertThatThrownBy(() -> downstream.call(DownstreamClients.CART, () -> {
            throw unauthorized;
        })).isSameAs(unauthorized);
    }

    @Test
    void restoresTheSecurityContextOfTheCallerInsideTheCall() {
        Authentication authentication = new TestingAuthenticationToken("alice", "secret");
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        try {
            Authentication inside = downstream.call(DownstreamClients.CART,
                    () -> SecurityContextHolder.getContext().getAuthentication());

            assertThat(inside).isSameAs(authentication);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
