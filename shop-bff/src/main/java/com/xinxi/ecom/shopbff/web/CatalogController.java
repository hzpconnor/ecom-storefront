package com.xinxi.ecom.shopbff.web;

import com.xinxi.ecom.commons.web.PageResponse;
import com.xinxi.ecom.shopbff.client.dto.CategoryNodeDto;
import com.xinxi.ecom.shopbff.service.CatalogService;
import com.xinxi.ecom.shopbff.view.HomeView;
import com.xinxi.ecom.shopbff.view.ProductCard;
import com.xinxi.ecom.shopbff.view.ProductDetailView;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Anonymous catalogue browsing.
 */
@RestController
public class CatalogController {

    private static final int MAX_QUERY_LENGTH = 100;

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/home")
    public HomeView home() {
        return catalogService.home();
    }

    @GetMapping("/categories")
    public List<CategoryNodeDto> categories() {
        return catalogService.categories();
    }

    @GetMapping("/products")
    public PageResponse<ProductCard> products(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", required = false) String sort,
            @RequestParam(name = "categoryId", required = false) UUID categoryId,
            @RequestParam(name = "q", required = false) String q) {
        return catalogService.products(RequestValidation.page(page), RequestValidation.size(size), sort, categoryId,
                RequestValidation.maxLength(q, MAX_QUERY_LENGTH, "q"));
    }

    @GetMapping("/products/{productId}")
    public ProductDetailView product(@PathVariable("productId") UUID productId) {
        return catalogService.product(productId);
    }
}
