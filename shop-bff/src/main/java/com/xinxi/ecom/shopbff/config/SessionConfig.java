package com.xinxi.ecom.shopbff.config;

import org.springframework.boot.session.autoconfigure.DefaultCookieSerializerCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Session cookie of the BFF: {@code ECOM_SESSION}, HttpOnly, Secure, SameSite=Lax, path {@code /}.
 * The session itself is stored in Redis database 1 under the namespace {@code ecom:session}.
 */
@Configuration
public class SessionConfig {

    public static final String COOKIE_NAME = "ECOM_SESSION";

    @Bean
    public DefaultCookieSerializerCustomizer shopSessionCookieCustomizer() {
        return serializer -> {
            serializer.setCookieName(COOKIE_NAME);
            serializer.setCookiePath("/");
            serializer.setUseHttpOnlyCookie(true);
            serializer.setUseSecureCookie(true);
            serializer.setSameSite("Lax");
        };
    }
}
