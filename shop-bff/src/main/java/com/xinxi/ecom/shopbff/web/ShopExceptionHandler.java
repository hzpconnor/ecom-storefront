package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.commons.web.ApiException;
import com.xinxi.ecom.commons.web.ProblemResponse;
import com.xinxi.ecom.commons.web.ProblemResponses;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Answers request parameters the framework rejects with {@code VALIDATION_ERROR}, the code the
 * storefront contract lists for validation failures. Every other failure is handled by the common
 * advice of {@code ecom-commons}.
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ShopExceptionHandler {

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {
        String message = UUID.class.equals(ex.getRequiredType()) ? "must be a UUID" : "has an invalid value";
        return validationFailed(request, List.of(new ApiException.FieldViolation(ex.getName(), message)));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ProblemResponse> handleMissingHeader(MissingRequestHeaderException ex,
            HttpServletRequest request) {
        return validationFailed(request,
                List.of(new ApiException.FieldViolation(ex.getHeaderName(), "is required")));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ProblemResponse> handleMissingParameter(MissingServletRequestParameterException ex,
            HttpServletRequest request) {
        return validationFailed(request,
                List.of(new ApiException.FieldViolation(ex.getParameterName(), "is required")));
    }

    private static ResponseEntity<ProblemResponse> validationFailed(HttpServletRequest request,
            List<ApiException.FieldViolation> errors) {
        return ProblemResponses.response(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Validation failed",
                "Request validation failed", request, errors);
    }
}
