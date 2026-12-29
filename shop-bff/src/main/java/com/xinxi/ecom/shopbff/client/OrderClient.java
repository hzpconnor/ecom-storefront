package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.CancelOrderRequest;
import com.xinxi.ecom.shopbff.client.dto.CreateOrderRequest;
import com.xinxi.ecom.shopbff.client.dto.OrderDetailDto;
import com.xinxi.ecom.shopbff.client.dto.OrderPageDto;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Order endpoints of order-service.
 */
@FeignClient(name = "order-service", url = "${ecom.clients.order-service.url}")
public interface OrderClient {

    @PostMapping("/api/v1/orders")
    OrderDetailDto createOrder(@RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody CreateOrderRequest request);

    @GetMapping("/api/v1/orders")
    OrderPageDto listMyOrders(@RequestParam("page") int page,
            @RequestParam("size") int size,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "status", required = false) String status);

    @GetMapping("/api/v1/orders/{orderId}")
    OrderDetailDto getOrder(@PathVariable("orderId") UUID orderId);

    @PostMapping("/api/v1/orders/{orderId}/cancel")
    OrderDetailDto cancelOrder(@PathVariable("orderId") UUID orderId, @RequestBody CancelOrderRequest request);
}
