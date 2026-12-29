package com.xinxi.ecom.shopbff.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;

/**
 * Rotates the CSRF token when a visitor signs in.
 *
 * <p>The platform default only clears the token and leaves the new one to be rendered later, but the
 * login filter does not continue the filter chain, so the answer of the callback would carry no
 * token at all. This strategy writes the rotated token into the answer of the callback.
 */
public class ShopCsrfAuthenticationStrategy implements SessionAuthenticationStrategy {

    private final CsrfTokenRepository tokenRepository;

    public ShopCsrfAuthenticationStrategy(CsrfTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Override
    public void onAuthentication(Authentication authentication, HttpServletRequest request,
            HttpServletResponse response) {
        if (tokenRepository.loadToken(request) == null) {
            return;
        }
        CsrfToken rotated = tokenRepository.generateToken(request);
        tokenRepository.saveToken(rotated, request, response);
        request.setAttribute(CsrfToken.class.getName(), rotated);
    }
}
