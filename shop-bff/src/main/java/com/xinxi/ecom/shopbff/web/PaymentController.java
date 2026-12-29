package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.commons.web.ApiException;
import com.xinxi.ecom.shopbff.client.dto.PaymentOutcome;
import com.xinxi.ecom.shopbff.service.PaymentService;
import com.xinxi.ecom.shopbff.view.PaymentView;
import com.xinxi.ecom.shopbff.web.dto.SimulatePaymentBody;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Payments of the signed in customer, including the simulated cashier.
 */
@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/{paymentId}")
    public PaymentView get(@PathVariable("paymentId") UUID paymentId) {
        return paymentService.get(paymentId);
    }

    @PostMapping("/{paymentId}/simulate")
    public PaymentView simulate(@PathVariable("paymentId") UUID paymentId,
            @Valid @RequestBody SimulatePaymentBody body) {
        PaymentOutcome outcome = RequestValidation.enumValue(PaymentOutcome.class, body.outcome(), "outcome");
        if (outcome == null) {
            throw ApiException.badRequest("VALIDATION_ERROR", "outcome is required");
        }
        return paymentService.simulate(paymentId, outcome);
    }
}
