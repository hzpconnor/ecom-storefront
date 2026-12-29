package com.xinxi.ecom.shopbff.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the storefront aggregation layer, bound from {@code ecom.shop.*}.
 *
 * @param publicBaseUrl    public base URL of the storefront, for example {@code https://shop.xinxi.space}
 * @param issuerUri        public OIDC issuer, for example {@code https://auth.xinxi.space/realms/ecom}
 * @param keycloakBaseUrl  in-cluster Keycloak base URL used for the back channel calls
 * @param realm            Keycloak realm
 * @param jwkSetUri        in-cluster JWKS endpoint used to validate the id token
 * @param clientId         OIDC client id
 * @param clientSecret     OIDC client secret
 */
@ConfigurationProperties(prefix = "ecom.shop")
public record ShopProperties(
        String publicBaseUrl,
        String issuerUri,
        String keycloakBaseUrl,
        String realm,
        String jwkSetUri,
        String clientId,
        String clientSecret) {

    /** Context path of the BFF; part of the OIDC redirect URI registered in Keycloak. */
    public static final String CONTEXT_PATH = "/api/shop";

    /** Path of the OAuth2 callback inside the application. */
    public static final String CALLBACK_PATH = "/login/oauth2/code/keycloak";

    /** Redirect URI of the authorization code flow; it must match the Keycloak client registration. */
    public String redirectUri() {
        return trimTrailingSlash(publicBaseUrl) + CONTEXT_PATH + CALLBACK_PATH;
    }

    /** Page the browser is sent to after a successful login. */
    public String postLoginRedirect() {
        return trimTrailingSlash(publicBaseUrl) + "/";
    }

    /** Absolute URL of a storefront path such as the simulated cashier {@code /pay/{paymentId}}. */
    public String publicUrl(String path) {
        if (path == null || path.isBlank()) {
            return trimTrailingSlash(publicBaseUrl);
        }
        return trimTrailingSlash(publicBaseUrl) + (path.startsWith("/") ? path : "/" + path);
    }

    /** Authorization endpoint the browser is redirected to. */
    public String authorizationUri() {
        return trimTrailingSlash(issuerUri) + "/protocol/openid-connect/auth";
    }

    /** Token endpoint used for the back channel code exchange and for token refresh. */
    public String tokenUri() {
        return trimTrailingSlash(keycloakBaseUrl) + "/realms/" + realm + "/protocol/openid-connect/token";
    }

    /** User info endpoint used for the OIDC user. */
    public String userInfoUri() {
        return trimTrailingSlash(keycloakBaseUrl) + "/realms/" + realm + "/protocol/openid-connect/userinfo";
    }

    private static String trimTrailingSlash(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }
}
