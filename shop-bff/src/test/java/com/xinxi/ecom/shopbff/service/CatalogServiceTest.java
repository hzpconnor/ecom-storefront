package com.xinxi.ecom.shopbff.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;

import com.xinxi.ecom.commons.web.PageResponse;
import com.xinxi.ecom.shopbff.client.InventoryClient;
import com.xinxi.ecom.shopbff.client.PricingClient;
import com.xinxi.ecom.shopbff.client.ProductClient;
import com.xinxi.ecom.shopbff.client.dto.CategoryNodeDto;
import com.xinxi.ecom.shopbff.client.dto.PriceDto;
import com.xinxi.ecom.shopbff.client.dto.ProductDetailDto;
import com.xinxi.ecom.shopbff.client.dto.ProductPageDto;
import com.xinxi.ecom.shopbff.client.dto.ProductSummaryDto;
import com.xinxi.ecom.shopbff.client.dto.SkuDto;
import com.xinxi.ecom.shopbff.client.dto.StockDto;
import com.xinxi.ecom.shopbff.downstream.Downstream;
import com.xinxi.ecom.shopbff.support.TestDownstream;
import com.xinxi.ecom.shopbff.view.HomeView;
import com.xinxi.ecom.shopbff.view.ProductCard;
import com.xinxi.ecom.shopbff.view.ProductDetailView;
import com.xinxi.ecom.shopbff.view.SkuView;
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
class CatalogServiceTest {

    private static final UUID PRODUCT_ID = UUID.fromString("22222222-2222-4222-8222-222222222201");
    private static final UUID CATEGORY_ID = UUID.fromString("11111111-1111-4111-8111-111111111101");
    private static final UUID SKU_ACTIVE = UUID.fromString("33333333-3333-4333-8333-333333333301");
    private static final UUID SKU_DISABLED = UUID.fromString("33333333-3333-4333-8333-333333333302");

    @Mock
    private ProductClient productClient;

    @Mock
    private PricingClient pricingClient;

    @Mock
    private InventoryClient inventoryClient;

    private CatalogService catalogService;

    @BeforeEach
    void setUp() {
        Downstream downstream = TestDownstream.passthrough();
        catalogService = new CatalogService(productClient,
                new PriceAndStockLookup(pricingClient, inventoryClient, downstream), downstream);
    }

    @Test
    void productCardsCarryThePriceRangeOfTheActiveSkus() {
        given(productClient.listProducts(0, 20, null, null, null)).willReturn(page());
        given(productClient.getProduct(PRODUCT_ID)).willReturn(detail());
        given(pricingClient.getPrices(any())).willReturn(List.of(
                new PriceDto(SKU_ACTIVE, 499900L, "CNY", Instant.now()),
                new PriceDto(SKU_DISABLED, 1L, "CNY", Instant.now())));

        PageResponse<ProductCard> result = catalogService.products(0, 20, null, null, null);

        assertThat(result.items()).hasSize(1);
        ProductCard card = result.items().get(0);
        assertThat(card.productId()).isEqualTo(PRODUCT_ID);
        assertThat(card.categoryName()).isEqualTo("digital");
        assertThat(card.minPriceCents()).isEqualTo(499900L);
        assertThat(card.maxPriceCents()).isEqualTo(499900L);
        assertThat(card.currency()).isEqualTo("CNY");
        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(1);
    }

    @Test
    void productCardWithoutAnyPriceFallsBackToZero() {
        given(productClient.listProducts(0, 20, null, null, null)).willReturn(page());
        given(productClient.getProduct(PRODUCT_ID)).willReturn(detail());
        given(pricingClient.getPrices(any())).willReturn(List.of());

        ProductCard card = catalogService.products(0, 20, null, null, null).items().get(0);

        assertThat(card.minPriceCents()).isZero();
        assertThat(card.maxPriceCents()).isZero();
        assertThat(card.currency()).isEqualTo("CNY");
    }

    @Test
    void productDetailAddsPriceAndStockPerSku() {
        given(productClient.getProduct(PRODUCT_ID)).willReturn(detail());
        given(pricingClient.getPrices(any())).willReturn(List.of(
                new PriceDto(SKU_ACTIVE, 499900L, "CNY", Instant.now())));
        given(inventoryClient.getStocks(any())).willReturn(List.of(
                new StockDto(SKU_ACTIVE, 50, 0, true, Instant.now())));

        ProductDetailView view = catalogService.product(PRODUCT_ID);

        assertThat(view.productId()).isEqualTo(PRODUCT_ID);
        assertThat(view.images()).isEmpty();
        assertThat(view.skus()).hasSize(2);
        SkuView active = view.skus().get(0);
        assertThat(active.skuId()).isEqualTo(SKU_ACTIVE);
        assertThat(active.priceCents()).isEqualTo(499900L);
        assertThat(active.availableQty()).isEqualTo(50);
        assertThat(active.inStock()).isTrue();
        SkuView disabled = view.skus().get(1);
        assertThat(disabled.skuId()).isEqualTo(SKU_DISABLED);
        assertThat(disabled.priceCents()).isNull();
        assertThat(disabled.availableQty()).isZero();
        assertThat(disabled.inStock()).isFalse();
        assertThat(view.minPriceCents()).isEqualTo(499900L);
        assertThat(view.maxPriceCents()).isEqualTo(499900L);
        assertThat(view.currency()).isEqualTo("CNY");
    }

    @Test
    void homeCombinesTheCategoryTreeAndTheFirstProductPage() {
        given(productClient.listCategories()).willReturn(List.of(
                new CategoryNodeDto(CATEGORY_ID, "digital", "digital", 10, List.of())));
        given(productClient.listProducts(eq(0), anyInt(), isNull(), isNull(), isNull())).willReturn(
                new ProductPageDto(List.of(), 0, CatalogService.HOME_PAGE_SIZE, 0, 0));

        HomeView home = catalogService.home();

        assertThat(home.categories()).hasSize(1);
        assertThat(home.categories().get(0).slug()).isEqualTo("digital");
        assertThat(home.featuredProducts()).isEmpty();
    }

    @Test
    void categoriesAreForwarded() {
        given(productClient.listCategories()).willReturn(List.of(
                new CategoryNodeDto(CATEGORY_ID, "digital", "digital", 10, List.of())));

        assertThat(catalogService.categories()).hasSize(1);
    }

    private static ProductPageDto page() {
        return new ProductPageDto(List.of(new ProductSummaryDto(PRODUCT_ID, "Phone X1", null, CATEGORY_ID, "digital",
                null, "ACTIVE", Instant.now())), 0, 20, 1, 1);
    }

    private static ProductDetailDto detail() {
        return new ProductDetailDto(PRODUCT_ID, "Phone X1", null, "A phone", CATEGORY_ID, "digital", "ACTIVE",
                List.of(), List.of(
                        new SkuDto(SKU_ACTIVE, PRODUCT_ID, "X1-BLK-256", Map.of("color", "black"), "ACTIVE",
                                Instant.now(), Instant.now()),
                        new SkuDto(SKU_DISABLED, PRODUCT_ID, "X1-WHT-512", Map.of("color", "white"), "DISABLED",
                                Instant.now(), Instant.now())),
                Instant.now(), Instant.now());
    }
}
