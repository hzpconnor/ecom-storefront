package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.shopbff.client.dto.CancelOrderRequest;
import com.xinxi.ecom.shopbff.client.dto.OrderPageDto;
import com.xinxi.ecom.shopbff.client.dto.OrderStatus;
import com.xinxi.ecom.shopbff.service.OrderService;
import com.xinxi.ecom.shopbff.view.OrderDetailView;
import com.xinxi.ecom.shopbff.view.PaymentView;
import com.xinxi.ecom.shopbff.web.dto.CreateShopOrderRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Orders of the signed in customer.
 */
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDetailView create(@RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateShopOrderRequest request) {
        RequestValidation.uuid(idempotencyKey, "Idempotency-Key");
        return orderService.create(idempotencyKey, request);
    }

    @GetMapping
    public OrderPageDto list(@RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "status", required = false) String status) {
        OrderStatus orderStatus = RequestValidation.enumValue(OrderStatus.class, status, "status");
        return orderService.list(RequestValidation.page(page), RequestValidation.size(size), sort, orderStatus);
    }

    @GetMapping("/{orderId}")
    public OrderDetailView get(@PathVariable("orderId") UUID orderId) {
        return orderService.get(orderId);
    }

    @PostMapping("/{orderId}/cancel")
    public OrderDetailView cancel(@PathVariable("orderId") UUID orderId,
            @Valid @RequestBody(required = false) CancelOrderRequest request) {
        return orderService.cancel(orderId, request);
    }

    @PostMapping("/{orderId}/pay")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentView pay(@PathVariable("orderId") UUID orderId) {
        return orderService.pay(orderId);
    }
}
