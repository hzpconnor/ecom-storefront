package com.xinxi.ecom.shopbff.service;

import com.xinxi.ecom.shopbff.client.CartClient;
import com.xinxi.ecom.shopbff.client.ProductClient;
import com.xinxi.ecom.shopbff.client.PromotionClient;
import com.xinxi.ecom.shopbff.client.UserClient;
import com.xinxi.ecom.shopbff.client.dto.AddItemRequest;
import com.xinxi.ecom.shopbff.client.dto.AddressDto;
import com.xinxi.ecom.shopbff.client.dto.CalculatedLine;
import com.xinxi.ecom.shopbff.client.dto.CalculationLine;
import com.xinxi.ecom.shopbff.client.dto.CalculationRequest;
import com.xinxi.ecom.shopbff.client.dto.CalculationResult;
import com.xinxi.ecom.shopbff.client.dto.CartDto;
import com.xinxi.ecom.shopbff.client.dto.CartItemDto;
import com.xinxi.ecom.shopbff.client.dto.PriceDto;
import com.xinxi.ecom.shopbff.client.dto.SkuIdsRequest;
import com.xinxi.ecom.shopbff.client.dto.SkuSummaryDto;
import com.xinxi.ecom.shopbff.client.dto.StockDto;
import com.xinxi.ecom.shopbff.client.dto.UpdateItemRequest;
import com.xinxi.ecom.shopbff.client.dto.UserCouponDto;
import com.xinxi.ecom.shopbff.client.dto.UserCouponPageDto;
import com.xinxi.ecom.shopbff.downstream.Downstream;
import com.xinxi.ecom.shopbff.downstream.DownstreamClients;
import com.xinxi.ecom.shopbff.view.CartLineView;
import com.xinxi.ecom.shopbff.view.CartView;
import com.xinxi.ecom.shopbff.view.CheckoutView;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Shopping cart of the storefront: the identifiers and quantities of cart-service enriched with the
 * product snapshot, the current price, the stock and the authoritative discount calculation of
 * promotion-service.
 */
@Service
public class CartService {

    public static final String DEFAULT_CURRENCY = "CNY";

    /** Upper bound of the coupon list of the checkout page. */
    public static final int COUPON_PAGE_SIZE = 100;

    private static final String ACTIVE = "ACTIVE";
    private static final String AVAILABLE = "AVAILABLE";

    private final CartClient cartClient;
    private final ProductClient productClient;
    private final PromotionClient promotionClient;
    private final UserClient userClient;
    private final PriceAndStockLookup lookup;
    private final Downstream downstream;

    public CartService(CartClient cartClient, ProductClient productClient, PromotionClient promotionClient,
            UserClient userClient, PriceAndStockLookup lookup, Downstream downstream) {
        this.cartClient = cartClient;
        this.productClient = productClient;
        this.promotionClient = promotionClient;
        this.userClient = userClient;
        this.lookup = lookup;
        this.downstream = downstream;
    }

    public CartView cart() {
        return build(downstream.call(DownstreamClients.CART, cartClient::getCart), null);
    }

    public CartView addItem(AddItemRequest request) {
        return build(downstream.call(DownstreamClients.CART, () -> cartClient.addItem(request)), null);
    }

    public CartView updateItem(UUID skuId, UpdateItemRequest request) {
        return build(downstream.call(DownstreamClients.CART, () -> cartClient.updateItem(skuId, request)), null);
    }

    public CartView removeItem(UUID skuId) {
        return build(downstream.call(DownstreamClients.CART, () -> cartClient.removeItem(skuId)), null);
    }

    public void clear() {
        downstream.call(DownstreamClients.CART, () -> {
            cartClient.clearCart();
            return null;
        });
    }

    public CheckoutView checkout(String couponCode) {
        CartView cart = build(downstream.call(DownstreamClients.CART, cartClient::getCart), couponCode);
        List<AddressDto> addresses = downstream.call(DownstreamClients.USER, userClient::listMyAddresses);
        List<AddressDto> savedAddresses = addresses == null ? List.of() : addresses;
        UUID defaultAddressId = savedAddresses.stream()
                .filter(address -> Boolean.TRUE.equals(address.isDefault()))
                .map(AddressDto::id)
                .findFirst()
                .orElse(null);
        UserCouponPageDto page = downstream.call(DownstreamClients.PROMOTION,
                () -> promotionClient.listMyCoupons(0, COUPON_PAGE_SIZE, AVAILABLE));
        List<UserCouponDto> coupons = page == null || page.items() == null ? List.of() : page.items();
        return new CheckoutView(cart, savedAddresses, defaultAddressId, coupons);
    }

    private CartView build(CartDto cart, String couponCode) {
        List<CartItemDto> items = cart == null || cart.items() == null ? List.of() : cart.items();
        if (items.isEmpty()) {
            return CartView.empty(DEFAULT_CURRENCY);
        }
        List<UUID> skuIds = items.stream().map(CartItemDto::skuId).distinct().toList();
        Map<UUID, SkuSummaryDto> summaries = summaries(skuIds);
        Map<UUID, PriceDto> prices = lookup.prices(skuIds);
        Map<UUID, StockDto> stocks = lookup.stocks(skuIds);

        List<CartItemDto> knownItems = items.stream().filter(item -> summaries.containsKey(item.skuId())).toList();
        List<CalculationLine> calculationLines = knownItems.stream()
                .filter(item -> prices.containsKey(item.skuId()))
                .map(item -> new CalculationLine(item.skuId(), null, item.quantity(),
                        prices.get(item.skuId()).priceCents()))
                .toList();
        CalculationResult calculation = calculationLines.isEmpty()
                ? null
                : downstream.call(DownstreamClients.PROMOTION,
                        () -> promotionClient.calculate(new CalculationRequest(calculationLines, couponCode)));
        Map<UUID, CalculatedLine> calculatedLines = new LinkedHashMap<>();
        if (calculation != null && calculation.items() != null) {
            for (CalculatedLine line : calculation.items()) {
                calculatedLines.putIfAbsent(line.skuId(), line);
            }
        }

        List<CartLineView> lines = new ArrayList<>();
        for (CartItemDto item : knownItems) {
            lines.add(line(item, summaries.get(item.skuId()), prices.get(item.skuId()), stocks.get(item.skuId()),
                    calculatedLines.get(item.skuId())));
        }
        int itemCount = lines.stream().mapToInt(CartLineView::quantity).sum();
        if (calculation == null) {
            return new CartView(lines, itemCount, 0L, 0L, 0L, 0L, 0L, DEFAULT_CURRENCY, null, null);
        }
        return new CartView(lines, itemCount, calculation.subtotalCents(), calculation.promotionDiscountCents(),
                calculation.couponDiscountCents(), calculation.discountTotalCents(), calculation.payableCents(),
                calculation.currency() == null ? DEFAULT_CURRENCY : calculation.currency(),
                calculation.appliedPromotion(), calculation.appliedCoupon());
    }

    private Map<UUID, SkuSummaryDto> summaries(List<UUID> skuIds) {
        Map<UUID, SkuSummaryDto> summaries = new LinkedHashMap<>();
        List<SkuSummaryDto> result = downstream.call(DownstreamClients.PRODUCT,
                () -> productClient.getSkuSummaries(new SkuIdsRequest(skuIds)));
        if (result != null) {
            for (SkuSummaryDto summary : result) {
                summaries.put(summary.skuId(), summary);
            }
        }
        return summaries;
    }

    private static CartLineView line(CartItemDto item, SkuSummaryDto summary, PriceDto price, StockDto stock,
            CalculatedLine calculated) {
        Long unitPrice = price == null ? null : price.priceCents();
        long lineTotal = calculated != null
                ? calculated.lineTotalCents()
                : (unitPrice == null ? 0L : unitPrice * item.quantity());
        long lineDiscount = calculated != null ? calculated.lineDiscountCents() : 0L;
        long linePayable = calculated != null ? calculated.linePayableCents() : lineTotal;
        int availableQty = stock == null ? 0 : stock.availableQty();
        boolean inStock = stock != null && stock.inStock();
        boolean purchasable = ACTIVE.equals(summary.productStatus())
                && ACTIVE.equals(summary.skuStatus())
                && unitPrice != null
                && inStock;
        return new CartLineView(item.skuId(), item.quantity(), summary.productId(), summary.productTitle(),
                summary.skuCode(), summary.specs(), summary.imageUrl(), unitPrice, lineTotal, lineDiscount,
                linePayable, availableQty, inStock, purchasable);
    }
}
