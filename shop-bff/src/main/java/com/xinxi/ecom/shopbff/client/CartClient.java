package com.xinxi.ecom.shopbff.client;

import com.xinxi.ecom.shopbff.client.dto.AddItemRequest;
import com.xinxi.ecom.shopbff.client.dto.CartDto;
import com.xinxi.ecom.shopbff.client.dto.UpdateItemRequest;
import java.util.UUID;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * Cart endpoints of cart-service.
 */
@FeignClient(name = "cart-service", url = "${ecom.clients.cart-service.url}")
public interface CartClient {

    @GetMapping("/api/v1/cart")
    CartDto getCart();

    @DeleteMapping("/api/v1/cart")
    void clearCart();

    @PostMapping("/api/v1/cart/items")
    CartDto addItem(@RequestBody AddItemRequest request);

    @PutMapping("/api/v1/cart/items/{skuId}")
    CartDto updateItem(@PathVariable("skuId") UUID skuId, @RequestBody UpdateItemRequest request);

    @DeleteMapping("/api/v1/cart/items/{skuId}")
    CartDto removeItem(@PathVariable("skuId") UUID skuId);
}
