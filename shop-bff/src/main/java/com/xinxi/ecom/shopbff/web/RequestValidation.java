package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.commons.web.ApiException;
import java.util.UUID;

/**
 * Validation of request parameters that the framework cannot answer with {@code VALIDATION_ERROR}
 * on its own.
 */
public final class RequestValidation {

    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 100;

    private RequestValidation() {
    }

    public static int page(int page) {
        if (page < 0) {
            throw ApiException.badRequest("VALIDATION_ERROR", "page must be at least 0");
        }
        return page;
    }

    public static int size(int size) {
        if (size < 1 || size > MAX_SIZE) {
            throw ApiException.badRequest("VALIDATION_ERROR", "size must be between 1 and " + MAX_SIZE);
        }
        return size;
    }

    public static String maxLength(String value, int max, String field) {
        if (value != null && value.length() > max) {
            throw ApiException.badRequest("VALIDATION_ERROR", field + " must be at most " + max + " characters");
        }
        return value;
    }

    public static <E extends Enum<E>> E enumValue(Class<E> type, String value, String field) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("VALIDATION_ERROR", field + " has an unsupported value: " + value);
        }
    }

    public static UUID uuid(String value, String field) {
        if (value == null || value.isBlank()) {
            throw ApiException.badRequest("VALIDATION_ERROR", field + " is required");
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("VALIDATION_ERROR", field + " must be a UUID");
        }
    }
}
