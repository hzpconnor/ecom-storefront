package com.xinxi.ecom.shopbff.downstream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.xinxi.ecom.commons.web.ApiException;
import com.xinxi.ecom.commons.web.RequestIdFilter;
import feign.RequestTemplate;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

class ShopTokenPropagationInterceptorTest {

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
        MDC.clear();
    }

    @Test
    void anonymousCallsCarryNoAuthorizationHeader() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken("key", "anonymous",
                List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));
        RequestTemplate template = new RequestTemplate();

        new ShopTokenPropagationInterceptor(mock(OAuth2AuthorizedClientManager.class)).apply(template);

        assertThat(template.headers().get(HttpHeaders.AUTHORIZATION)).isNull();
    }

    @Test
    void forwardsTheAccessTokenAndTheCorrelationId() {
        SecurityContextHolder.getContext().setAuthentication(authentication());
        MDC.put(RequestIdFilter.MDC_KEY, "0f3a1c7e-request-id");
        OAuth2AuthorizedClientManager manager = mock(OAuth2AuthorizedClientManager.class);
        when(manager.authorize(any())).thenReturn(authorizedClient());
        RequestTemplate template = new RequestTemplate();

        new ShopTokenPropagationInterceptor(manager).apply(template);

        assertThat(template.headers().get(HttpHeaders.AUTHORIZATION))
                .containsExactly("Bearer access-token-of-the-session");
        assertThat(template.headers().get(RequestIdFilter.HEADER)).containsExactly("0f3a1c7e-request-id");
    }

    @Test
    void replacesAnAuthorizationHeaderThatIsAlreadyPresent() {
        SecurityContextHolder.getContext().setAuthentication(authentication());
        OAuth2AuthorizedClientManager manager = mock(OAuth2AuthorizedClientManager.class);
        when(manager.authorize(any())).thenReturn(authorizedClient());
        RequestTemplate template = new RequestTemplate();
        template.header(HttpHeaders.AUTHORIZATION, "Bearer stale");

        new ShopTokenPropagationInterceptor(manager).apply(template);

        assertThat(template.headers().get(HttpHeaders.AUTHORIZATION))
                .containsExactly("Bearer access-token-of-the-session");
    }

    @Test
    void failsWithUnauthorizedWhenTheSessionCannotBeAuthorized() {
        SecurityContextHolder.getContext().setAuthentication(authentication());
        OAuth2AuthorizedClientManager manager = mock(OAuth2AuthorizedClientManager.class);
        when(manager.authorize(any())).thenThrow(new IllegalStateException("no authorized client"));

        assertThatThrownBy(() -> new ShopTokenPropagationInterceptor(manager).apply(new RequestTemplate()))
                .isInstanceOf(ApiException.class)
                .satisfies(thrown -> assertThat(((ApiException) thrown).code()).isEqualTo("UNAUTHORIZED"));
    }

    private static OAuth2AuthenticationToken authentication() {
        OAuth2User principal = new DefaultOAuth2User(List.of(new SimpleGrantedAuthority("ROLE_customer")),
                Map.of("sub", "11111111-1111-4111-8111-111111111111"), "sub");
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "keycloak");
    }

    private static OAuth2AuthorizedClient authorizedClient() {
        ClientRegistration registration = ClientRegistration.withRegistrationId("keycloak")
                .clientId("ecom-shop-bff")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("https://shop.xinxi.space/api/shop/login/oauth2/code/keycloak")
                .authorizationUri("https://auth.xinxi.space/realms/ecom/protocol/openid-connect/auth")
                .tokenUri("http://keycloak:8080/realms/ecom/protocol/openid-connect/token")
                .build();
        OAuth2AccessToken accessToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER,
                "access-token-of-the-session", Instant.now(), Instant.now().plusSeconds(900), Set.of("openid"));
        return new OAuth2AuthorizedClient(registration, "11111111-1111-4111-8111-111111111111", accessToken);
    }
}
