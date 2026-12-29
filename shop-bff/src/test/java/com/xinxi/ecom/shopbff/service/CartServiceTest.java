package com.xinxi.ecom.shopbff.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;

import com.xinxi.ecom.shopbff.client.CartClient;
import com.xinxi.ecom.shopbff.client.InventoryClient;
import com.xinxi.ecom.shopbff.client.PricingClient;
import com.xinxi.ecom.shopbff.client.ProductClient;
import com.xinxi.ecom.shopbff.client.PromotionClient;
import com.xinxi.ecom.shopbff.client.UserClient;
import com.xinxi.ecom.shopbff.client.dto.AddressDto;
import com.xinxi.ecom.shopbff.client.dto.AppliedCoupon;
import com.xinxi.ecom.shopbff.client.dto.AppliedPromotion;
import com.xinxi.ecom.shopbff.client.dto.CalculatedLine;
import com.xinxi.ecom.shopbff.client.dto.CalculationRequest;
import com.xinxi.ecom.shopbff.client.dto.CalculationResult;
import com.xinxi.ecom.shopbff.client.dto.CartDto;
import com.xinxi.ecom.shopbff.client.dto.CartItemDto;
import com.xinxi.ecom.shopbff.client.dto.PriceDto;
import com.xinxi.ecom.shopbff.client.dto.SkuSummaryDto;
import com.xinxi.ecom.shopbff.client.dto.StockDto;
import com.xinxi.ecom.shopbff.client.dto.UserCouponDto;
import com.xinxi.ecom.shopbff.client.dto.UserCouponPageDto;
import com.xinxi.ecom.shopbff.downstream.Downstream;
import com.xinxi.ecom.shopbff.support.TestDownstream;
import com.xinxi.ecom.shopbff.view.CartLineView;
import com.xinxi.ecom.shopbff.view.CartView;
import com.xinxi.ecom.shopbff.view.CheckoutView;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    private static final UUID PRODUCT_ID = UUID.fromString("22222222-2222-4222-8222-222222222201");
    private static final UUID SKU_ID = UUID.fromString("33333333-3333-4333-8333-333333333301");
    private static final UUID UNKNOWN_SKU_ID = UUID.fromString("33333333-3333-4333-8333-333333333399");
    private static final UUID ADDRESS_ID = UUID.fromString("55555555-5555-4555-8555-555555555501");

    @Mock
    private CartClient cartClient;

    @Mock
    private ProductClient productClient;

    @Mock
    private PromotionClient promotionClient;

    @Mock
    private UserClient userClient;

    @Mock
    private PricingClient pricingClient;

    @Mock
    private InventoryClient inventoryClient;

    private CartService cartService;

    @BeforeEach
    void setUp() {
        Downstream downstream = TestDownstream.passthrough();
        cartService = new CartService(cartClient, productClient, promotionClient, userClient,
                new PriceAndStockLookup(pricingClient, inventoryClient, downstream), downstream);
    }

    @Test
    void cartLinesCarryProductPriceStockAndDiscounts() {
        given(cartClient.getCart()).willReturn(new CartDto(List.of(new CartItemDto(SKU_ID, 2, Instant.now())), 2,
                Instant.now()));
        given(productClient.getSkuSummaries(any())).willReturn(List.of(summary()));
        given(pricingClient.getPrices(any())).willReturn(List.of(new PriceDto(SKU_ID, 499900L, "CNY", Instant.now())));
        given(inventoryClient.getStocks(any())).willReturn(List.of(new StockDto(SKU_ID, 50, 0, true, Instant.now())));
        given(promotionClient.calculate(any())).willReturn(calculation());

        CartView view = cartService.cart();

        assertThat(view.items()).hasSize(1);
        CartLineView line = view.items().get(0);
        assertThat(line.skuId()).isEqualTo(SKU_ID);
        assertThat(line.productTitle()).isEqualTo("Phone X1");
        assertThat(line.unitPriceCents()).isEqualTo(499900L);
        assertThat(line.lineTotalCents()).isEqualTo(999800L);
        assertThat(line.lineDiscountCents()).isEqualTo(5000L);
        assertThat(line.linePayableCents()).isEqualTo(994800L);
        assertThat(line.availableQty()).isEqualTo(50);
        assertThat(line.inStock()).isTrue();
        assertThat(line.purchasable()).isTrue();
        assertThat(view.itemCount()).isEqualTo(2);
        assertThat(view.subtotalCents()).isEqualTo(999800L);
        assertThat(view.promotionDiscountCents()).isEqualTo(5000L);
        assertThat(view.couponDiscountCents()).isZero();
        assertThat(view.payableCents()).isEqualTo(994800L);
        assertThat(view.currency()).isEqualTo("CNY");
        assertThat(view.appliedPromotion()).isNotNull();
        assertThat(view.appliedCoupon()).isNull();
    }

    @Test
    void unknownSkusAreNotRendered() {
        given(cartClient.getCart()).willReturn(new CartDto(List.of(
                new CartItemDto(SKU_ID, 1, Instant.now()),
                new CartItemDto(UNKNOWN_SKU_ID, 3, Instant.now())), 4, Instant.now()));
        given(productClient.getSkuSummaries(any())).willReturn(List.of(summary()));
        given(pricingClient.getPrices(any())).willReturn(List.of(new PriceDto(SKU_ID, 499900L, "CNY", Instant.now())));
        given(inventoryClient.getStocks(any())).willReturn(List.of());
        given(promotionClient.calculate(any())).willReturn(calculation());

        CartView view = cartService.cart();

        assertThat(view.items()).hasSize(1);
        assertThat(view.itemCount()).isEqualTo(1);
    }

    @Test
    void emptyCartHasNoLinesAndNoTotals() {
        given(cartClient.getCart()).willReturn(new CartDto(List.of(), 0, null));

        CartView view = cartService.cart();

        assertThat(view.items()).isEmpty();
        assertThat(view.itemCount()).isZero();
        assertThat(view.subtotalCents()).isZero();
        assertThat(view.payableCents()).isZero();
        assertThat(view.currency()).isEqualTo("CNY");
    }

    @Test
    void checkoutAddsAddressesAndUsableCoupons() {
        given(cartClient.getCart()).willReturn(new CartDto(List.of(), 0, null));
        given(userClient.listMyAddresses()).willReturn(List.of(
                new AddressDto(ADDRESS_ID, "Alice", "13800000000", "Zhejiang", "Hangzhou", "Xihu", "1 Road", null,
                        Boolean.TRUE, Instant.now())));
        given(promotionClient.listMyCoupons(anyInt(), anyInt(), anyString())).willReturn(
                new UserCouponPageDto(List.of(coupon()), 0, 100, 1, 1));

        CheckoutView checkout = cartService.checkout("WELCOME50");

        assertThat(checkout.cart().items()).isEmpty();
        assertThat(checkout.addresses()).hasSize(1);
        assertThat(checkout.defaultAddressId()).isEqualTo(ADDRESS_ID);
        assertThat(checkout.coupons()).hasSize(1);
    }

    private static SkuSummaryDto summary() {
        return new SkuSummaryDto(SKU_ID, PRODUCT_ID, "Phone X1", "X1-BLK-256", Map.of("color", "black"), null,
                "ACTIVE", "ACTIVE");
    }

    private static CalculationResult calculation() {
        return new CalculationResult(
                List.of(new CalculatedLine(SKU_ID, 2, 499900L, 999800L, 5000L, 994800L)),
                999800L, 5000L, 0L, 5000L, 994800L, "CNY",
                new AppliedPromotion(UUID.randomUUID(), "Full reduction", "FULL_REDUCTION", 5000L), null);
    }

    private static UserCouponDto coupon() {
        return new UserCouponDto(UUID.randomUUID(), UUID.randomUUID(), "WELCOME50", "Welcome coupon", "FIXED_OFF",
                20000L, 5000L, null, UUID.randomUUID(), "AVAILABLE", null, Instant.now(), null, null,
                Instant.now().plusSeconds(86400));
    }
}
