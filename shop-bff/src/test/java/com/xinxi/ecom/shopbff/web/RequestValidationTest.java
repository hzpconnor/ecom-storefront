package com.xinxi.ecom.shopbff.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.xinxi.ecom.commons.web.ApiException;
import com.xinxi.ecom.shopbff.client.dto.OrderStatus;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RequestValidationTest {

    @Test
    void acceptsValidPages() {
        assertThat(RequestValidation.page(0)).isZero();
        assertThat(RequestValidation.size(100)).isEqualTo(100);
    }

    @Test
    void rejectsInvalidPages() {
        assertThatThrownBy(() -> RequestValidation.page(-1)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> RequestValidation.size(0)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> RequestValidation.size(101)).isInstanceOf(ApiException.class);
    }

    @Test
    void parsesKnownEnumValues() {
        assertThat(RequestValidation.enumValue(OrderStatus.class, "PAID", "status")).isEqualTo(OrderStatus.PAID);
        assertThat(RequestValidation.enumValue(OrderStatus.class, null, "status")).isNull();
        assertThat(RequestValidation.enumValue(OrderStatus.class, "", "status")).isNull();
    }

    @Test
    void rejectsUnknownEnumValues() {
        assertThatThrownBy(() -> RequestValidation.enumValue(OrderStatus.class, "SHIPPING", "status"))
                .isInstanceOf(ApiException.class)
                .satisfies(thrown -> assertThat(((ApiException) thrown).code()).isEqualTo("VALIDATION_ERROR"));
    }

    @Test
    void parsesUuids() {
        UUID uuid = UUID.randomUUID();

        assertThat(RequestValidation.uuid(uuid.toString(), "Idempotency-Key")).isEqualTo(uuid);
        assertThatThrownBy(() -> RequestValidation.uuid("not-a-uuid", "Idempotency-Key"))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> RequestValidation.uuid(null, "Idempotency-Key")).isInstanceOf(ApiException.class);
    }

    @Test
    void checksTheMaximumLength() {
        assertThat(RequestValidation.maxLength(null, 3, "q")).isNull();
        assertThat(RequestValidation.maxLength("abc", 3, "q")).isEqualTo("abc");
        assertThatThrownBy(() -> RequestValidation.maxLength("abcd", 3, "q")).isInstanceOf(ApiException.class);
    }
}
