package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.PriceDto;
import com.xinxi.ecom.shopbff.client.dto.SkuIdsRequest;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Price endpoints of pricing-service.
 */
@FeignClient(name = "pricing-service", url = "${ecom.clients.pricing-service.url}")
public interface PricingClient {

    @PostMapping("/api/v1/prices/skus:batch")
    List<PriceDto> getPrices(@RequestBody SkuIdsRequest request);
}
