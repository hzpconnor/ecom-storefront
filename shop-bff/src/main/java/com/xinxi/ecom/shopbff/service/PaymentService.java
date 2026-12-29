package com.xinxi.ecom.shopbff.service;

import com.xinxi.ecom.shopbff.client.PaymentClient;
import com.xinxi.ecom.shopbff.client.dto.PaymentDto;
import com.xinxi.ecom.shopbff.client.dto.SimulatePaymentRequest;
import com.xinxi.ecom.shopbff.client.dto.PaymentOutcome;
import com.xinxi.ecom.shopbff.config.ShopProperties;
import com.xinxi.ecom.shopbff.downstream.Downstream;
import com.xinxi.ecom.shopbff.downstream.DownstreamClients;
import com.xinxi.ecom.shopbff.view.PaymentView;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Payments of the storefront, including the simulated cashier.
 */
@Service
public class PaymentService {

    private final PaymentClient paymentClient;
    private final Downstream downstream;
    private final ShopProperties properties;

    public PaymentService(PaymentClient paymentClient, Downstream downstream, ShopProperties properties) {
        this.paymentClient = paymentClient;
        this.downstream = downstream;
        this.properties = properties;
    }

    public PaymentView get(UUID paymentId) {
        return toView(downstream.call(DownstreamClients.PAYMENT, () -> paymentClient.getPayment(paymentId)));
    }

    public PaymentView simulate(UUID paymentId, PaymentOutcome outcome) {
        return toView(downstream.call(DownstreamClients.PAYMENT,
                () -> paymentClient.simulatePayment(paymentId, new SimulatePaymentRequest(outcome, null))));
    }

    public PaymentView toView(PaymentDto payment) {
        String cashierPath = payment.cashierPath() == null || payment.cashierPath().isBlank()
                ? "/pay/" + payment.paymentId()
                : payment.cashierPath();
        return new PaymentView(payment.paymentId(), payment.orderId(), payment.userId(), payment.amountCents(),
                payment.currency(), payment.method(), payment.status(), payment.attemptNo(), cashierPath,
                payment.expiresAt(), payment.completedAt(), payment.createdAt(),
                properties.publicUrl(cashierPath));
    }
}
