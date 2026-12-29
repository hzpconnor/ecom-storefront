package com.xinxi.ecom.shopbff.service;

import com.xinxi.ecom.shopbff.client.InventoryClient;
import com.xinxi.ecom.shopbff.client.PricingClient;
import com.xinxi.ecom.shopbff.client.dto.PriceDto;
import com.xinxi.ecom.shopbff.client.dto.SkuIdsRequest;
import com.xinxi.ecom.shopbff.client.dto.StockDto;
import com.xinxi.ecom.shopbff.downstream.Downstream;
import com.xinxi.ecom.shopbff.downstream.DownstreamClients;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Batch lookups of prices and stock. The batch endpoints of pricing-service and inventory-service
 * accept at most 200 identifiers per call, longer lists are split.
 */
@Component
public class PriceAndStockLookup {

    public static final int MAX_BATCH_SIZE = 200;

    private final PricingClient pricingClient;
    private final InventoryClient inventoryClient;
    private final Downstream downstream;

    public PriceAndStockLookup(PricingClient pricingClient, InventoryClient inventoryClient, Downstream downstream) {
        this.pricingClient = pricingClient;
        this.inventoryClient = inventoryClient;
        this.downstream = downstream;
    }

    /** Prices of the SKUs that have one; SKUs without a price are absent from the result. */
    public Map<UUID, PriceDto> prices(Collection<UUID> skuIds) {
        Map<UUID, PriceDto> result = new LinkedHashMap<>();
        for (List<UUID> chunk : chunks(skuIds)) {
            List<PriceDto> prices = downstream.call(DownstreamClients.PRICING,
                    () -> pricingClient.getPrices(new SkuIdsRequest(chunk)));
            if (prices != null) {
                for (PriceDto price : prices) {
                    result.put(price.skuId(), price);
                }
            }
        }
        return result;
    }

    /** Stock of the SKUs that exist; unknown SKUs are absent from the result. */
    public Map<UUID, StockDto> stocks(Collection<UUID> skuIds) {
        Map<UUID, StockDto> result = new LinkedHashMap<>();
        for (List<UUID> chunk : chunks(skuIds)) {
            List<StockDto> stocks = downstream.call(DownstreamClients.INVENTORY,
                    () -> inventoryClient.getStocks(new SkuIdsRequest(chunk)));
            if (stocks != null) {
                for (StockDto stock : stocks) {
                    result.put(stock.skuId(), stock);
                }
            }
        }
        return result;
    }

    private static List<List<UUID>> chunks(Collection<UUID> skuIds) {
        List<UUID> distinct = skuIds.stream().distinct().toList();
        List<List<UUID>> chunks = new ArrayList<>();
        for (int start = 0; start < distinct.size(); start += MAX_BATCH_SIZE) {
            chunks.add(distinct.subList(start, Math.min(start + MAX_BATCH_SIZE, distinct.size())));
        }
        return chunks;
    }
}
