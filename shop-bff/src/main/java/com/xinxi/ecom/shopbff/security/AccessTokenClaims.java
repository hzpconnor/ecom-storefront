package com.xinxi.ecom.shopbff.security;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Reads the claims of an access token without verifying its signature.
 *
 * <p>The BFF only uses this to find the realm roles of the signed in user when the id token does not
 * carry them. The token itself was received from the token endpoint of Keycloak and is forwarded
 * unchanged; the services validate it on their own.
 */
public final class AccessTokenClaims {

    private static final TypeReference<Map<String, Object>> CLAIMS = new TypeReference<>() {
    };

    private AccessTokenClaims() {
    }

    /**
     * @return the claims of the token, or an empty map when the value is not a JWT
     */
    public static Map<String, Object> read(ObjectMapper objectMapper, String token) {
        if (token == null) {
            return Map.of();
        }
        String[] parts = token.split("\\.");
        if (parts.length < 2) {
            return Map.of();
        }
        try {
            byte[] payload = Base64.getUrlDecoder().decode(parts[1]);
            return objectMapper.readValue(new String(payload, StandardCharsets.UTF_8), CLAIMS);
        } catch (RuntimeException e) {
            return Map.of();
        }
    }
}
