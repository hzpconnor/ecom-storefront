package com.xinxi.ecom.shopbff.view;

import com.xinxi.ecom.shopbff.client.dto.CategoryNodeDto;
import java.util.List;

/**
 * Home page: category tree plus the first page of active products.
 */
public record HomeView(List<CategoryNodeDto> categories, List<ProductCard> featuredProducts) {
}
