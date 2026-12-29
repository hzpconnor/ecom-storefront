package com.xinxi.ecom.shopbff.client.dto;

import com.xinxi.ecom.commons.model.Address;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Shipment of shipping-service.
 */
public record ShipmentDto(UUID shipmentId, UUID orderId, UUID userId, String status, String carrier, String trackingNo,
        Address address, List<ShipmentItemDto> items, Instant dispatchedAt, Instant deliveredAt, Instant createdAt,
        Instant updatedAt) {
}
