package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.ShipmentDto;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Shipment endpoints of shipping-service.
 */
@FeignClient(name = "shipping-service", url = "${ecom.clients.shipping-service.url}")
public interface ShippingClient {

    @GetMapping("/api/v1/shipments/order/{orderId}")
    ShipmentDto getShipmentByOrder(@PathVariable("orderId") UUID orderId);
}
