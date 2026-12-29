package com.xinxi.ecom.shopbff.service;

import com.xinxi.ecom.commons.web.PageResponse;
import com.xinxi.ecom.shopbff.client.ProductClient;
import com.xinxi.ecom.shopbff.client.dto.CategoryNodeDto;
import com.xinxi.ecom.shopbff.client.dto.PriceDto;
import com.xinxi.ecom.shopbff.client.dto.ProductDetailDto;
import com.xinxi.ecom.shopbff.client.dto.ProductPageDto;
import com.xinxi.ecom.shopbff.client.dto.ProductSummaryDto;
import com.xinxi.ecom.shopbff.client.dto.SkuDto;
import com.xinxi.ecom.shopbff.client.dto.StockDto;
import com.xinxi.ecom.shopbff.downstream.Downstream;
import com.xinxi.ecom.shopbff.downstream.DownstreamClients;
import com.xinxi.ecom.shopbff.view.HomeView;
import com.xinxi.ecom.shopbff.view.ProductCard;
import com.xinxi.ecom.shopbff.view.ProductDetailView;
import com.xinxi.ecom.shopbff.view.SkuView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Catalogue browsing: category tree, product cards enriched with the price range and product details
 * enriched with price and stock per SKU.
 */
@Service
public class CatalogService {

    /** Size of the product page shown on the home page. */
    public static final int HOME_PAGE_SIZE = 8;

    public static final String DEFAULT_CURRENCY = "CNY";

    private static final String ACTIVE = "ACTIVE";

    private final ProductClient productClient;
    private final PriceAndStockLookup lookup;
    private final Downstream downstream;

    public CatalogService(ProductClient productClient, PriceAndStockLookup lookup, Downstream downstream) {
        this.productClient = productClient;
        this.lookup = lookup;
        this.downstream = downstream;
    }

    public HomeView home() {
        List<CategoryNodeDto> categories = categories();
        ProductPageDto page = downstream.call(DownstreamClients.PRODUCT,
                () -> productClient.listProducts(0, HOME_PAGE_SIZE, null, null, null));
        return new HomeView(categories, cards(page.items()));
    }

    public List<CategoryNodeDto> categories() {
        List<CategoryNodeDto> categories = downstream.call(DownstreamClients.PRODUCT, productClient::listCategories);
        return categories == null ? List.of() : categories;
    }

    public PageResponse<ProductCard> products(int page, int size, String sort, UUID categoryId, String q) {
        ProductPageDto result = downstream.call(DownstreamClients.PRODUCT,
                () -> productClient.listProducts(page, size, sort, categoryId, q));
        return PageResponse.of(cards(result.items()), result.page(), result.size(), result.totalElements());
    }

    public ProductDetailView product(UUID productId) {
        ProductDetailDto detail = downstream.call(DownstreamClients.PRODUCT,
                () -> productClient.getProduct(productId));
        List<SkuDto> skus = detail.skus() == null ? List.of() : detail.skus();
        List<UUID> skuIds = skus.stream().map(SkuDto::skuId).toList();
        Map<UUID, PriceDto> prices = lookup.prices(skuIds);
        Map<UUID, StockDto> stocks = lookup.stocks(skuIds);
        List<SkuView> views = new ArrayList<>();
        for (SkuDto sku : skus) {
            PriceDto price = prices.get(sku.skuId());
            StockDto stock = stocks.get(sku.skuId());
            int availableQty = stock == null ? 0 : stock.availableQty();
            boolean inStock = stock != null && stock.inStock();
            views.add(new SkuView(sku.skuId(), sku.skuCode(), sku.specs(), sku.status(),
                    price == null ? null : price.priceCents(),
                    price == null || price.currency() == null ? DEFAULT_CURRENCY : price.currency(),
                    availableQty, inStock));
        }
        List<Long> activePrices = views.stream()
                .filter(view -> ACTIVE.equals(view.status()) && view.priceCents() != null)
                .map(SkuView::priceCents)
                .toList();
        Long minPrice = activePrices.isEmpty() ? null : activePrices.stream().mapToLong(Long::longValue).min().getAsLong();
        Long maxPrice = activePrices.isEmpty() ? null : activePrices.stream().mapToLong(Long::longValue).max().getAsLong();
        String currency = views.stream().map(SkuView::currency).filter(Objects::nonNull).findFirst()
                .orElse(DEFAULT_CURRENCY);
        return new ProductDetailView(detail.productId(), detail.title(), detail.subtitle(), detail.description(),
                detail.categoryId(), detail.categoryName(), detail.images() == null ? List.of() : detail.images(),
                views, minPrice, maxPrice, currency);
    }

    private List<ProductCard> cards(List<ProductSummaryDto> products) {
        if (products == null || products.isEmpty()) {
            return List.of();
        }
        Map<UUID, List<SkuDto>> skusByProduct = new LinkedHashMap<>();
        for (ProductSummaryDto product : products) {
            ProductDetailDto detail = downstream.call(DownstreamClients.PRODUCT,
                    () -> productClient.getProduct(product.productId()));
            skusByProduct.put(product.productId(), detail.skus() == null ? List.of() : detail.skus());
        }
        List<UUID> skuIds = skusByProduct.values().stream()
                .flatMap(List::stream)
                .filter(sku -> ACTIVE.equals(sku.status()))
                .map(SkuDto::skuId)
                .toList();
        Map<UUID, PriceDto> prices = lookup.prices(skuIds);
        List<ProductCard> cards = new ArrayList<>();
        for (ProductSummaryDto product : products) {
            cards.add(card(product, skusByProduct.get(product.productId()), prices));
        }
        return cards;
    }

    private static ProductCard card(ProductSummaryDto product, List<SkuDto> skus, Map<UUID, PriceDto> prices) {
        List<PriceDto> activePrices = skus.stream()
                .filter(sku -> ACTIVE.equals(sku.status()))
                .map(sku -> prices.get(sku.skuId()))
                .filter(Objects::nonNull)
                .toList();
        long minPrice = activePrices.stream().mapToLong(PriceDto::priceCents).min().orElse(0L);
        long maxPrice = activePrices.stream().mapToLong(PriceDto::priceCents).max().orElse(0L);
        String currency = activePrices.stream().map(PriceDto::currency).filter(Objects::nonNull).findFirst()
                .orElse(DEFAULT_CURRENCY);
        return new ProductCard(product.productId(), product.title(), product.subtitle(), product.categoryId(),
                product.categoryName(), product.mainImageUrl(), minPrice, maxPrice, currency);
    }
}
