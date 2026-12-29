package com.xinxi.ecom.shopbff.config;

import com.xinxi.ecom.commons.web.ProblemResponses;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import tools.jackson.databind.ObjectMapper;

/**
 * Answers an access denial with problem details. A CSRF failure uses the code {@code CSRF_INVALID},
 * everything else {@code FORBIDDEN}.
 */
public class ShopAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public ShopAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        if (accessDeniedException instanceof CsrfException) {
            ProblemResponses.write(objectMapper, request, response, HttpStatus.FORBIDDEN, "CSRF_INVALID",
                    "Forbidden", "CSRF token is missing or invalid");
            return;
        }
        ProblemResponses.write(objectMapper, request, response, HttpStatus.FORBIDDEN, "FORBIDDEN",
                "Forbidden", "Access is denied");
    }
}
