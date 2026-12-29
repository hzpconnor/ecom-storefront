package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.shopbff.client.dto.AddItemRequest;
import com.xinxi.ecom.shopbff.client.dto.UpdateItemRequest;
import com.xinxi.ecom.shopbff.service.CartService;
import com.xinxi.ecom.shopbff.view.CartView;
import com.xinxi.ecom.shopbff.view.CheckoutView;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cart and checkout of the signed in customer.
 */
@RestController
public class CartController {

    private static final int MAX_COUPON_CODE_LENGTH = 32;

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping("/cart")
    public CartView cart() {
        return cartService.cart();
    }

    @DeleteMapping("/cart")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearCart() {
        cartService.clear();
    }

    @PostMapping("/cart/items")
    public CartView addItem(@Valid @RequestBody AddItemRequest request) {
        return cartService.addItem(request);
    }

    @PutMapping("/cart/items/{skuId}")
    public CartView updateItem(@PathVariable("skuId") UUID skuId, @Valid @RequestBody UpdateItemRequest request) {
        return cartService.updateItem(skuId, request);
    }

    @DeleteMapping("/cart/items/{skuId}")
    public CartView removeItem(@PathVariable("skuId") UUID skuId) {
        return cartService.removeItem(skuId);
    }

    @GetMapping("/checkout")
    public CheckoutView checkout(@RequestParam(name = "couponCode", required = false) String couponCode) {
        return cartService.checkout(RequestValidation.maxLength(couponCode, MAX_COUPON_CODE_LENGTH, "couponCode"));
    }
}
