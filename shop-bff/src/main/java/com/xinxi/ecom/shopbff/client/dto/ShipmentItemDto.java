package com.xinxi.ecom.shopbff.client.dto;

import java.util.UUID;

/**
 * Line of a shipment.
 */
public record ShipmentItemDto(UUID skuId, String productTitle, String skuCode, String imageUrl, int quantity) {
}
