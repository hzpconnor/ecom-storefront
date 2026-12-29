package com.xinxi.ecom.shopbff.service;

import com.xinxi.ecom.shopbff.view.SessionUser;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

/**
 * Session of the current visitor. The BFF never exposes a token; it only tells the storefront who is
 * signed in.
 */
@Service
public class SessionService {

    public SessionUser current() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof OAuth2AuthenticationToken token) || !authentication.isAuthenticated()) {
            return SessionUser.anonymous();
        }
        OAuth2User principal = token.getPrincipal();
        Map<String, Object> attributes = principal.getAttributes();
        return new SessionUser(true, userId(attributes.get("sub")), string(attributes.get("email")),
                displayName(attributes), roles(attributes, authentication));
    }

    private static UUID userId(Object subject) {
        if (subject == null) {
            return null;
        }
        try {
            return UUID.fromString(subject.toString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String displayName(Map<String, Object> attributes) {
        String name = string(attributes.get("name"));
        if (name != null && !name.isBlank()) {
            return name;
        }
        String preferredUsername = string(attributes.get("preferred_username"));
        if (preferredUsername != null && !preferredUsername.isBlank()) {
            return preferredUsername;
        }
        return string(attributes.get("email"));
    }

    private static List<String> roles(Map<String, Object> attributes, Authentication authentication) {
        List<String> roles = new ArrayList<>();
        Object realmAccess = attributes.get("realm_access");
        if (realmAccess instanceof Map<?, ?> access && access.get("roles") instanceof Collection<?> collection) {
            for (Object role : collection) {
                roles.add(String.valueOf(role));
            }
        }
        if (roles.isEmpty()) {
            for (GrantedAuthority authority : authentication.getAuthorities()) {
                String name = authority.getAuthority();
                if (name.startsWith("ROLE_")) {
                    roles.add(name.substring("ROLE_".length()));
                }
            }
        }
        return List.copyOf(roles);
    }

    private static String string(Object value) {
        return value == null ? null : value.toString();
    }
}
