package com.xinxi.ecom.shopbff.config;

import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;

/**
 * Sends the browser back to the storefront after a successful login. The BFF only serves the API,
 * so the target is always the public storefront URL.
 */
public class ShopAuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    public ShopAuthenticationSuccessHandler(String targetUrl) {
        setDefaultTargetUrl(targetUrl);
        setAlwaysUseDefaultTargetUrl(true);
    }
}
