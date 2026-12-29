package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.CategoryNodeDto;
import com.xinxi.ecom.shopbff.client.dto.ProductDetailDto;
import com.xinxi.ecom.shopbff.client.dto.ProductPageDto;
import com.xinxi.ecom.shopbff.client.dto.SkuIdsRequest;
import com.xinxi.ecom.shopbff.client.dto.SkuSummaryDto;
import java.util.List;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Catalogue endpoints of product-service.
 */
@FeignClient(name = "product-service", url = "${ecom.clients.product-service.url}")
public interface ProductClient {

    @GetMapping("/api/v1/categories")
    List<CategoryNodeDto> listCategories();

    @GetMapping("/api/v1/products")
    ProductPageDto listProducts(@RequestParam("page") int page,
            @RequestParam("size") int size,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "categoryId", required = false) UUID categoryId,
            @RequestParam(value = "q", required = false) String q);

    @GetMapping("/api/v1/products/{productId}")
    ProductDetailDto getProduct(@PathVariable("productId") UUID productId);

    @PostMapping("/api/v1/products/summaries")
    List<SkuSummaryDto> getSkuSummaries(@RequestBody SkuIdsRequest request);
}
