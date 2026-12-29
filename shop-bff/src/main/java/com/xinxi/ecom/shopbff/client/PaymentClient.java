package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.CreatePaymentRequest;
import com.xinxi.ecom.shopbff.client.dto.PaymentDto;
import com.xinxi.ecom.shopbff.client.dto.SimulatePaymentRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Payment endpoints of payment-service, including the simulated cashier.
 */
@FeignClient(name = "payment-service", url = "${ecom.clients.payment-service.url}")
public interface PaymentClient {

    @PostMapping("/api/v1/payments")
    PaymentDto createPayment(@RequestBody CreatePaymentRequest request);

    @GetMapping("/api/v1/payments/{paymentId}")
    PaymentDto getPayment(@PathVariable("paymentId") UUID paymentId);

    @GetMapping("/api/v1/payments/order/{orderId}")
    List<PaymentDto> listPaymentsByOrder(@PathVariable("orderId") UUID orderId);

    @PostMapping("/api/v1/payments/{paymentId}/simulate")
    PaymentDto simulatePayment(@PathVariable("paymentId") UUID paymentId,
            @RequestBody SimulatePaymentRequest request);
}
