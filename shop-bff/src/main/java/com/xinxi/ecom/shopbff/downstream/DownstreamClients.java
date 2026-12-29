package com.xinxi.ecom.shopbff.downstream;

import java.util.List;

/**
 * Identifiers of the downstream services. They are used as Feign client names and as circuit
 * breaker ids.
 */
public final class DownstreamClients {

    public static final String USER = "user-service";
    public static final String PRODUCT = "product-service";
    public static final String PRICING = "pricing-service";
    public static final String INVENTORY = "inventory-service";
    public static final String CART = "cart-service";
    public static final String ORDER = "order-service";
    public static final String PAYMENT = "payment-service";
    public static final String PROMOTION = "promotion-service";
    public static final String SHIPPING = "shipping-service";
    public static final String NOTIFICATION = "notification-service";

    public static final List<String> ALL = List.of(USER, PRODUCT, PRICING, INVENTORY, CART, ORDER, PAYMENT, PROMOTION,
            SHIPPING, NOTIFICATION);

    private DownstreamClients() {
    }
}
