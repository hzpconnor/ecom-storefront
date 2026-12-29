package com.xinxi.ecom.shopbff.config;

import com.xinxi.ecom.commons.security.ProblemAuthenticationEntryPoint;
import com.xinxi.ecom.shopbff.security.AccessTokenClaims;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;
import tools.jackson.databind.ObjectMapper;

/**
 * Security of the storefront BFF.
 *
 * <ul>
 *   <li>OIDC authorization code flow against the Keycloak client {@code ecom-shop-bff}; the session
 *       lives in Redis and is referenced by the HttpOnly cookie {@code ECOM_SESSION}.</li>
 *   <li>CSRF protection with the readable cookie {@code XSRF-TOKEN} and the header
 *       {@code X-XSRF-TOKEN}; a missing or invalid token is answered with 403 {@code CSRF_INVALID}.</li>
 *   <li>Catalogue browsing and registration are anonymous, everything else needs a session and
 *       answers 401 {@code UNAUTHORIZED} as problem+json instead of redirecting the caller.</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public CookieCsrfTokenRepository csrfTokenRepository() {
        CookieCsrfTokenRepository repository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        repository.setCookiePath("/");
        return repository;
    }

    @Bean
    public AuthenticationEntryPoint authenticationEntryPoint(ObjectMapper objectMapper) {
        return new ProblemAuthenticationEntryPoint(objectMapper);
    }

    @Bean
    public AccessDeniedHandler accessDeniedHandler(ObjectMapper objectMapper) {
        return new ShopAccessDeniedHandler(objectMapper);
    }

    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler(ShopProperties properties) {
        return new ShopAuthenticationSuccessHandler(properties.postLoginRedirect());
    }

    /**
     * Maps the Keycloak realm roles to {@code ROLE_*} authorities, the same way the resource server
     * services do. Keycloak puts the realm roles into the access token; when the id token does not
     * carry them they are taken from the access token of the authorized client.
     */
    @Bean
    public OAuth2UserService<OidcUserRequest, OidcUser> oidcUserService(ObjectMapper objectMapper) {
        OidcUserService delegate = new OidcUserService();
        return userRequest -> {
            OidcUser user = delegate.loadUser(userRequest);
            Map<String, Object> claims = new LinkedHashMap<>(user.getIdToken().getClaims());
            List<GrantedAuthority> realmRoles = realmRoles(claims);
            if (realmRoles.isEmpty()) {
                Map<String, Object> accessTokenClaims = AccessTokenClaims.read(objectMapper,
                        userRequest.getAccessToken().getTokenValue());
                if (accessTokenClaims.get("realm_access") != null) {
                    claims.put("realm_access", accessTokenClaims.get("realm_access"));
                    realmRoles = realmRoles(claims);
                }
            }
            Set<GrantedAuthority> authorities = new LinkedHashSet<>(user.getAuthorities());
            authorities.addAll(realmRoles);
            String nameAttribute = userRequest.getClientRegistration().getProviderDetails().getUserInfoEndpoint()
                    .getUserNameAttributeName();
            OidcIdToken idToken = new OidcIdToken(user.getIdToken().getTokenValue(), user.getIdToken().getIssuedAt(),
                    user.getIdToken().getExpiresAt(), claims);
            return new DefaultOidcUser(new ArrayList<>(authorities), idToken, user.getUserInfo(),
                    nameAttribute == null ? "sub" : nameAttribute);
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, CookieCsrfTokenRepository csrfTokenRepository,
            AuthenticationEntryPoint authenticationEntryPoint, AccessDeniedHandler accessDeniedHandler,
            AuthenticationSuccessHandler authenticationSuccessHandler) throws Exception {
        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfTokenRepository)
                        // The SPA reads the raw token from the cookie and echoes it in the header.
                        .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler())
                        .sessionAuthenticationStrategy(new ShopCsrfAuthenticationStrategy(csrfTokenRepository)))
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .requestMatchers("/oauth2/authorization/**", "/login/oauth2/code/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/auth/me", "/home", "/categories", "/products",
                                "/products/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/register").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(login -> login.successHandler(authenticationSuccessHandler))
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessHandler((request, response, authentication) ->
                                response.setStatus(HttpServletResponse.SC_NO_CONTENT))
                        .deleteCookies("ECOM_SESSION"))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler));
        return http.build();
    }

    static List<GrantedAuthority> realmRoles(Map<String, Object> claims) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        Object realmAccess = claims.get("realm_access");
        if (realmAccess instanceof Map<?, ?> access) {
            Object roles = access.get("roles");
            if (roles instanceof Collection<?> collection) {
                for (Object role : collection) {
                    authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
                }
            }
        }
        return authorities;
    }
}
