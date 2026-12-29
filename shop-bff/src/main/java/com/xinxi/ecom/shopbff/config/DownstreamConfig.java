package com.xinxi.ecom.shopbff.config;

import com.xinxi.ecom.commons.web.ApiException;
import com.xinxi.ecom.shopbff.downstream.DownstreamClients;
import com.xinxi.ecom.shopbff.downstream.ShopTokenPropagationInterceptor;
import feign.RequestInterceptor;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import java.time.Duration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JConfigBuilder;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;

/**
 * Wiring of the downstream calls: token propagation, circuit breakers and the no-store header.
 */
@Configuration
public class DownstreamConfig {

    @Bean
    public FilterRegistrationBean<CacheControlFilter> cacheControlFilter() {
        FilterRegistrationBean<CacheControlFilter> registration = new FilterRegistrationBean<>(new CacheControlFilter());
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        registration.addUrlPatterns("/*");
        return registration;
    }

    @Bean
    public RequestInterceptor shopTokenPropagationInterceptor(OAuth2AuthorizedClientManager authorizedClientManager) {
        return new ShopTokenPropagationInterceptor(authorizedClientManager);
    }

    /**
     * Same settings as the platform defaults, but business answers of a downstream service (4xx, and
     * the 401 of an expired session) do not count as a circuit failure.
     */
    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory> shopCircuitBreakerCustomizer() {
        return factory -> {
            for (String id : DownstreamClients.ALL) {
                factory.configure(builder -> builder
                        .circuitBreakerConfig(CircuitBreakerConfig.custom()
                                .failureRateThreshold(50.0f)
                                .slowCallRateThreshold(50.0f)
                                .slowCallDurationThreshold(Duration.ofSeconds(3))
                                .waitDurationInOpenState(Duration.ofSeconds(10))
                                .permittedNumberOfCallsInHalfOpenState(3)
                                .slidingWindowSize(10)
                                .minimumNumberOfCalls(5)
                                .ignoreExceptions(ApiException.class)
                                .build())
                        .timeLimiterConfig(TimeLimiterConfig.custom()
                                .timeoutDuration(Duration.ofSeconds(5))
                                .build()), id);
            }
        };
    }
}
