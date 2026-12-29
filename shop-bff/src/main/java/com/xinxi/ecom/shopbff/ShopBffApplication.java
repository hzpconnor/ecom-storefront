package com.xinxi.ecom.shopbff;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Storefront aggregation layer. It owns the browser session (OIDC authorization code flow, Spring
 * Session in Redis), protects state changing requests with CSRF and aggregates the business
 * services behind the context path {@code /api/shop}.
 */
@SpringBootApplication
@EnableFeignClients
@ConfigurationPropertiesScan
public class ShopBffApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShopBffApplication.class, args);
    }
}
