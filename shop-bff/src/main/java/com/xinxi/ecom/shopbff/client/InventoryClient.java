package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.SkuIdsRequest;
import com.xinxi.ecom.shopbff.client.dto.StockDto;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Stock endpoints of inventory-service.
 */
@FeignClient(name = "inventory-service", url = "${ecom.clients.inventory-service.url}")
public interface InventoryClient {

    @PostMapping("/api/v1/inventory/skus:batch")
    List<StockDto> getStocks(@RequestBody SkuIdsRequest request);
}
