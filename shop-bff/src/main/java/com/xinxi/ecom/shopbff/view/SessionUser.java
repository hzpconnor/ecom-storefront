package com.xinxi.ecom.shopbff.view;

import java.util.List;
import java.util.UUID;

/**
 * Session of the current visitor, see {@code api/shop-bff.yaml#/components/schemas/SessionUser}.
 */
public record SessionUser(boolean authenticated, UUID userId, String email, String displayName, List<String> roles) {

    public static SessionUser anonymous() {
        return new SessionUser(false, null, null, null, List.of());
    }
}
