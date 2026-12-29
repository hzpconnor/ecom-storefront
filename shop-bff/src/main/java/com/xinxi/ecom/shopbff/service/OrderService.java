package com.xinxi.ecom.shopbff.service;

import com.xinxi.ecom.commons.web.ApiException;
import com.xinxi.ecom.shopbff.client.CartClient;
import com.xinxi.ecom.shopbff.client.OrderClient;
import com.xinxi.ecom.shopbff.client.PaymentClient;
import com.xinxi.ecom.shopbff.client.ShippingClient;
import com.xinxi.ecom.shopbff.client.dto.CancelOrderRequest;
import com.xinxi.ecom.shopbff.client.dto.CartDto;
import com.xinxi.ecom.shopbff.client.dto.CartItemDto;
import com.xinxi.ecom.shopbff.client.dto.CreateOrderItem;
import com.xinxi.ecom.shopbff.client.dto.CreateOrderRequest;
import com.xinxi.ecom.shopbff.client.dto.CreatePaymentRequest;
import com.xinxi.ecom.shopbff.client.dto.OrderDetailDto;
import com.xinxi.ecom.shopbff.client.dto.OrderPageDto;
import com.xinxi.ecom.shopbff.client.dto.OrderStatus;
import com.xinxi.ecom.shopbff.client.dto.PaymentDto;
import com.xinxi.ecom.shopbff.client.dto.ShipmentDto;
import com.xinxi.ecom.shopbff.downstream.Downstream;
import com.xinxi.ecom.shopbff.downstream.DownstreamClients;
import com.xinxi.ecom.shopbff.view.OrderDetailView;
import com.xinxi.ecom.shopbff.view.PaymentView;
import com.xinxi.ecom.shopbff.web.dto.CreateShopOrderRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Orders of the storefront. An order is created from the cart of the session; the detail view adds
 * the payment and the shipment of the order.
 */
@Service
public class OrderService {

    private final CartClient cartClient;
    private final OrderClient orderClient;
    private final PaymentClient paymentClient;
    private final ShippingClient shippingClient;
    private final PaymentService paymentService;
    private final Downstream downstream;

    public OrderService(CartClient cartClient, OrderClient orderClient, PaymentClient paymentClient,
            ShippingClient shippingClient, PaymentService paymentService, Downstream downstream) {
        this.cartClient = cartClient;
        this.orderClient = orderClient;
        this.paymentClient = paymentClient;
        this.shippingClient = shippingClient;
        this.paymentService = paymentService;
        this.downstream = downstream;
    }

    public OrderDetailView create(String idempotencyKey, CreateShopOrderRequest request) {
        CartDto cart = downstream.call(DownstreamClients.CART, cartClient::getCart);
        List<CartItemDto> items = cart == null || cart.items() == null ? List.of() : cart.items();
        if (items.isEmpty()) {
            throw ApiException.badRequest("CART_EMPTY", "The cart is empty");
        }
        List<CreateOrderItem> lines = items.stream()
                .map(item -> new CreateOrderItem(item.skuId(), item.quantity()))
                .toList();
        CreateOrderRequest createOrderRequest = new CreateOrderRequest(lines, request.addressId(),
                request.couponCode(), request.remark());
        OrderDetailDto order = downstream.call(DownstreamClients.ORDER,
                () -> orderClient.createOrder(idempotencyKey, createOrderRequest));
        return toView(order);
    }

    public OrderPageDto list(int page, int size, String sort, OrderStatus status) {
        String statusName = status == null ? null : status.name();
        return downstream.call(DownstreamClients.ORDER,
                () -> orderClient.listMyOrders(page, size, sort, statusName));
    }

    public OrderDetailView get(UUID orderId) {
        return toView(downstream.call(DownstreamClients.ORDER, () -> orderClient.getOrder(orderId)));
    }

    public OrderDetailView cancel(UUID orderId, CancelOrderRequest request) {
        CancelOrderRequest cancelRequest = request == null ? new CancelOrderRequest(null) : request;
        return toView(downstream.call(DownstreamClients.ORDER,
                () -> orderClient.cancelOrder(orderId, cancelRequest)));
    }

    public PaymentView pay(UUID orderId) {
        PaymentDto payment = downstream.call(DownstreamClients.PAYMENT,
                () -> paymentClient.createPayment(new CreatePaymentRequest(orderId)));
        return paymentService.toView(payment);
    }

    private OrderDetailView toView(OrderDetailDto order) {
        return new OrderDetailView(order.orderId(), order.orderNo(), order.userId(), order.status(), order.items(),
                order.itemsTotalCents(), order.promotionDiscountCents(), order.couponDiscountCents(),
                order.discountTotalCents(), order.payableCents(), order.currency(), order.couponCode(),
                order.expiresAt(), order.createdAt(), order.paymentId(), order.shippingAddress(), order.remark(),
                order.cancelReason(), order.paidAt(), order.shippedAt(), order.completedAt(), order.cancelledAt(),
                order.refundedAt(), order.updatedAt(), order.statusHistory(), payment(order), shipment(order.orderId()));
    }

    /**
     * The payment of the order: the one the order points at, otherwise the newest attempt of the
     * order. An order without any payment attempt has no payment.
     */
    private PaymentDto payment(OrderDetailDto order) {
        try {
            if (order.paymentId() != null) {
                return downstream.call(DownstreamClients.PAYMENT, () -> paymentClient.getPayment(order.paymentId()));
            }
            List<PaymentDto> payments = downstream.call(DownstreamClients.PAYMENT,
                    () -> paymentClient.listPaymentsByOrder(order.orderId()));
            return payments == null || payments.isEmpty() ? null : payments.get(0);
        } catch (ApiException e) {
            if (HttpStatus.NOT_FOUND.equals(e.status())) {
                return null;
            }
            throw e;
        }
    }

    /** The shipment of the order; an order that is not paid yet has none. */
    private ShipmentDto shipment(UUID orderId) {
        try {
            return downstream.call(DownstreamClients.SHIPPING, () -> shippingClient.getShipmentByOrder(orderId));
        } catch (ApiException e) {
            if (HttpStatus.NOT_FOUND.equals(e.status())) {
                return null;
            }
            throw e;
        }
    }
}
