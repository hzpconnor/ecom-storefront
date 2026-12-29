package com.xinxi.ecom.shopbff;

import static org.assertj.core.api.Assertions.assertThat;

import com.xinxi.ecom.commons.test.AbstractInfraIT;
import com.xinxi.ecom.shopbff.downstream.DownstreamClients;
import com.xinxi.ecom.shopbff.support.DownstreamStub;
import com.xinxi.ecom.shopbff.support.DownstreamStub.StubResponse;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Integration test of the storefront BFF against embedded Redis (sessions) and a stub of Keycloak and
 * of the ten business services. The OAuth2 login is a real authorization code flow against the stub,
 * so the session cookie, the CSRF cookie, the authorized client and the token propagation are
 * exercised end to end.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ShopBffIT extends AbstractInfraIT {

    private static final String PUBLIC_BASE_URL = "http://shop.test";
    private static final String CONTEXT_PATH = "/api/shop";
    private static final String CALLBACK_PATH = "/login/oauth2/code/keycloak";
    private static final String REDIRECT_URI = PUBLIC_BASE_URL + CONTEXT_PATH + CALLBACK_PATH;

    private static final UUID USER_ID = UUID.fromString("44444444-4444-4444-8444-444444444444");
    private static final UUID CATEGORY_ID = UUID.fromString("11111111-1111-4111-8111-111111111101");
    private static final UUID PRODUCT_ID = UUID.fromString("22222222-2222-4222-8222-222222222201");
    private static final UUID SKU_ID = UUID.fromString("33333333-3333-4333-8333-333333333301");
    private static final UUID ADDRESS_ID = UUID.fromString("55555555-5555-4555-8555-555555555501");
    private static final UUID ORDER_ID = UUID.fromString("66666666-6666-4666-8666-666666666601");
    private static final UUID PAYMENT_ID = UUID.fromString("77777777-7777-4777-8777-777777777701");
    private static final UUID SHIPMENT_ID = UUID.fromString("88888888-8888-4888-8888-888888888801");
    private static final UUID NOTIFICATION_ID = UUID.fromString("99999999-9999-4999-8999-999999999901");

    private static final DownstreamStub STUB = DownstreamStub.start();

    @DynamicPropertySource
    static void registerStubProperties(DynamicPropertyRegistry registry) {
        registry.add("ecom.shop.public-base-url", () -> PUBLIC_BASE_URL);
        registry.add("ecom.shop.issuer-uri", () -> STUB.baseUrl() + "/keycloak/realms/ecom");
        registry.add("ecom.shop.keycloak-base-url", () -> STUB.baseUrl() + "/keycloak");
        registry.add("ecom.shop.jwk-set-uri",
                () -> STUB.baseUrl() + "/keycloak/realms/ecom/protocol/openid-connect/certs");
        registry.add("ecom.shop.realm", () -> "ecom");
        registry.add("ecom.shop.client-id", () -> "ecom-shop-bff");
        registry.add("ecom.shop.client-secret", () -> "test-client-secret");
        for (String service : DownstreamClients.ALL) {
            registry.add("ecom.clients." + service + ".url", () -> STUB.serviceUrl(service));
        }
    }

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private SessionRepository<? extends Session> sessionRepository;

    private HttpClient httpClient;
    private final Map<String, String> cookies = new LinkedHashMap<>();

    @BeforeEach
    void setUp() {
        STUB.clearRoutes();
        STUB.clearRequests();
        STUB.setIssuer(STUB.baseUrl() + "/keycloak/realms/ecom");
        STUB.setClientId("ecom-shop-bff");
        STUB.setUser(USER_ID, "alice@example.com", "Alice Example", List.of("customer"));
        STUB.setRealmRolesInIdToken(true);
        STUB.setJwtAccessToken(false);
        cookies.clear();
        httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    // ---------------------------------------------------------------- anonymous browsing

    @Nested
    class AnonymousBrowsing {

        @Test
        void sessionOfAnAnonymousVisitor() throws Exception {
            Response response = get("/auth/me");

            assertThat(response.status()).isEqualTo(200);
            assertThat(json(response).path("authenticated").asBoolean()).isFalse();
            assertThat(json(response).path("roles").isArray()).isTrue();
            assertThat(json(response).path("roles")).isEmpty();
        }

        @Test
        void homeCombinesCategoriesAndTheFirstProductPage() throws Exception {
            stubCatalogue();

            Response response = get("/home");

            assertThat(response.status()).isEqualTo(200);
            JsonNode body = json(response);
            assertThat(body.path("categories")).hasSize(1);
            assertThat(body.path("featuredProducts")).hasSize(1);
            assertThat(body.path("featuredProducts").path(0).path("minPriceCents").asLong()).isEqualTo(499900L);
        }

        @Test
        void categoriesAreForwarded() throws Exception {
            stubCatalogue();

            Response response = get("/categories");

            assertThat(response.status()).isEqualTo(200);
            assertThat(json(response)).hasSize(1);
            assertThat(json(response).path(0).path("slug").asString()).isEqualTo("digital");
        }

        @Test
        void productListIsEnrichedWithThePriceRange() throws Exception {
            stubCatalogue();

            Response response = get("/products?page=0&size=20");

            assertThat(response.status()).isEqualTo(200);
            JsonNode body = json(response);
            assertThat(body.path("items")).hasSize(1);
            assertThat(body.path("items").path(0).path("productId").asString()).isEqualTo(PRODUCT_ID.toString());
            assertThat(body.path("items").path(0).path("minPriceCents").asLong()).isEqualTo(499900L);
            assertThat(body.path("items").path(0).path("maxPriceCents").asLong()).isEqualTo(499900L);
            assertThat(body.path("page").asInt()).isZero();
            assertThat(body.path("size").asInt()).isEqualTo(20);
            assertThat(body.path("totalElements").asLong()).isEqualTo(1L);
        }

        @Test
        void productDetailIsEnrichedWithPriceAndStock() throws Exception {
            stubCatalogue();

            Response response = get("/products/" + PRODUCT_ID);

            assertThat(response.status()).isEqualTo(200);
            JsonNode body = json(response);
            assertThat(body.path("productId").asString()).isEqualTo(PRODUCT_ID.toString());
            assertThat(body.path("skus")).hasSize(1);
            assertThat(body.path("skus").path(0).path("priceCents").asLong()).isEqualTo(499900L);
            assertThat(body.path("skus").path(0).path("availableQty").asInt()).isEqualTo(50);
            assertThat(body.path("skus").path(0).path("inStock").asBoolean()).isTrue();
            assertThat(body.path("minPriceCents").asLong()).isEqualTo(499900L);
        }

        @Test
        void unknownProductIsAnsweredWithTheDownstreamCode() throws Exception {
            STUB.respond(DownstreamClients.PRODUCT, "GET", "/api/v1/products/" + PRODUCT_ID,
                    StubResponse.problem(404, "PRODUCT_NOT_FOUND", "Product does not exist"));

            Response response = get("/products/" + PRODUCT_ID);

            assertThat(response.status()).isEqualTo(404);
            assertThat(json(response).path("code").asString()).isEqualTo("PRODUCT_NOT_FOUND");
        }

        @Test
        void downstreamServerErrorBecomesServiceUnavailable() throws Exception {
            STUB.respond(DownstreamClients.PRODUCT, "GET", "/api/v1/categories",
                    StubResponse.problem(500, "BOOM", "Downstream exploded"));

            Response response = get("/categories");

            assertThat(response.status()).isEqualTo(503);
            assertThat(json(response).path("code").asString()).isEqualTo("DOWNSTREAM_UNAVAILABLE");
        }

        @Test
        void responsesAreNeverCached() throws Exception {
            Response response = get("/auth/me");

            assertThat(response.headers().firstValue("Cache-Control")).contains("no-store");
        }

        @Test
        void correlationIdIsEchoedAndPropagated() throws Exception {
            stubCatalogue();

            Response response = send(request("/categories").header("X-Request-Id", "8f1c2d3e-request").GET());

            assertThat(response.headers().firstValue("X-Request-Id")).contains("8f1c2d3e-request");
            assertThat(STUB.lastRequest(DownstreamClients.PRODUCT).header("x-request-id"))
                    .isEqualTo("8f1c2d3e-request");
        }

        @Test
        void invalidPageSizeIsRejected() throws Exception {
            Response response = get("/products?page=0&size=500");

            assertThat(response.status()).isEqualTo(400);
            assertThat(json(response).path("code").asString()).isEqualTo("VALIDATION_ERROR");
        }
    }

    // ---------------------------------------------------------------- session, login and CSRF

    @Nested
    class SessionAndCsrf {

        @Test
        void authorizationEndpointRedirectsToKeycloak() throws Exception {
            Response response = get("/oauth2/authorization/keycloak");

            assertThat(response.status()).isEqualTo(302);
            String location = response.headers().firstValue("Location").orElseThrow();
            assertThat(location).startsWith(STUB.baseUrl() + "/keycloak/realms/ecom/protocol/openid-connect/auth");
            Map<String, String> parameters = DownstreamStub.queryParameters(URI.create(location).getRawQuery());
            assertThat(parameters.get("client_id")).isEqualTo("ecom-shop-bff");
            assertThat(parameters.get("redirect_uri")).isEqualTo(REDIRECT_URI);
            assertThat(parameters.get("response_type")).isEqualTo("code");
            assertThat(parameters.get("state")).isNotBlank();
            assertThat(parameters.get("nonce")).isNotBlank();
            assertThat(parameters.get("scope")).contains("openid");
        }

        @Test
        void sessionCookieHasTheContractAttributes() throws Exception {
            Response response = get("/oauth2/authorization/keycloak");

            String sessionCookie = response.headers().allValues("Set-Cookie").stream()
                    .filter(cookie -> cookie.startsWith("ECOM_SESSION="))
                    .findFirst()
                    .orElseThrow();
            assertThat(sessionCookie).contains("HttpOnly");
            assertThat(sessionCookie).contains("Secure");
            assertThat(sessionCookie).contains("SameSite=Lax");
            assertThat(sessionCookie).contains("Path=/");
        }

        @Test
        void sessionsAreStoredInRedis() {
            assertThat(sessionRepository.getClass().getName()).contains("redis");
        }

        @Test
        void rolesComeFromTheAccessTokenWhenTheIdTokenHasNone() throws Exception {
            STUB.setRealmRolesInIdToken(false);
            STUB.setJwtAccessToken(true);
            login();

            JsonNode body = json(get("/auth/me"));

            assertThat(body.path("authenticated").asBoolean()).isTrue();
            assertThat(body.path("roles").path(0).asString()).isEqualTo("customer");
        }

        @Test
        void loginEstablishesTheSession() throws Exception {
            login();

            Response me = get("/auth/me");

            assertThat(me.status()).isEqualTo(200);
            JsonNode body = json(me);
            assertThat(body.path("authenticated").asBoolean()).isTrue();
            assertThat(body.path("userId").asString()).isEqualTo(USER_ID.toString());
            assertThat(body.path("email").asString()).isEqualTo("alice@example.com");
            assertThat(body.path("displayName").asString()).isEqualTo("Alice Example");
            assertThat(body.path("roles").path(0).asString()).isEqualTo("customer");
        }

        @Test
        void loginRedirectsBackToTheStorefront() throws Exception {
            Response start = get("/oauth2/authorization/keycloak");
            String location = start.headers().firstValue("Location").orElseThrow();

            Response callback = followAuthorization(location);

            assertThat(callback.status()).isEqualTo(302);
            assertThat(callback.headers().firstValue("Location")).contains(PUBLIC_BASE_URL + "/");
        }

        @Test
        void stateChangingRequestWithoutCsrfTokenIsRejected() throws Exception {
            stubCart();
            login();
            cookies.remove("XSRF-TOKEN");

            Response response = send(request("/cart/items")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            "{\"skuId\":\"" + SKU_ID + "\",\"quantity\":1}")));

            assertThat(response.status()).isEqualTo(403);
            assertThat(json(response).path("code").asString()).isEqualTo("CSRF_INVALID");
        }

        @Test
        void registrationProxiesUserServiceAndCreatesNoSession() throws Exception {
            STUB.respond(DownstreamClients.USER, "POST", "/api/v1/users", StubResponse.json(201, """
                    {"userId":"44444444-4444-4444-8444-444444444444","email":"new@example.com",
                     "displayName":"New User","phone":null,"status":"ACTIVE","createdAt":"2026-01-01T00:00:00Z"}
                    """));
            get("/auth/me");

            Response response = post("/auth/register", """
                    {"email":"new@example.com","password":"secret-password","displayName":"New User"}
                    """);

            assertThat(response.status()).isEqualTo(201);
            assertThat(json(response).path("email").asString()).isEqualTo("new@example.com");
            assertThat(STUB.lastRequest(DownstreamClients.USER).body()).contains("secret-password");
            assertThat(json(get("/auth/me")).path("authenticated").asBoolean()).isFalse();
        }

        @Test
        void registrationWithoutCsrfTokenIsRejected() throws Exception {
            Response response = send(request("/auth/register")
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            "{\"email\":\"new@example.com\",\"password\":\"secret-password\",\"displayName\":\"N\"}")));

            assertThat(response.status()).isEqualTo(403);
            assertThat(json(response).path("code").asString()).isEqualTo("CSRF_INVALID");
        }

        @Test
        void protectedEndpointWithoutSessionIsUnauthorized() throws Exception {
            Response response = get("/cart");

            assertThat(response.status()).isEqualTo(401);
            assertThat(json(response).path("code").asString()).isEqualTo("UNAUTHORIZED");
        }

        @Test
        void logoutEndsTheSession() throws Exception {
            login();
            get("/auth/me");

            Response response = post("/logout", null);

            assertThat(response.status()).isEqualTo(204);
            assertThat(json(get("/auth/me")).path("authenticated").asBoolean()).isFalse();
        }
    }

    // ---------------------------------------------------------------- cart and checkout

    @Nested
    class CartAndCheckout {

        @Test
        void cartIsEnrichedWithProductPriceStockAndDiscounts() throws Exception {
            stubCart();
            login();

            Response response = get("/cart");

            assertThat(response.status()).isEqualTo(200);
            JsonNode body = json(response);
            assertThat(body.path("items")).hasSize(1);
            JsonNode line = body.path("items").path(0);
            assertThat(line.path("skuId").asString()).isEqualTo(SKU_ID.toString());
            assertThat(line.path("productTitle").asString()).isEqualTo("Phone X1");
            assertThat(line.path("unitPriceCents").asLong()).isEqualTo(499900L);
            assertThat(line.path("linePayableCents").asLong()).isEqualTo(994800L);
            assertThat(line.path("purchasable").asBoolean()).isTrue();
            assertThat(body.path("itemCount").asInt()).isEqualTo(2);
            assertThat(body.path("payableCents").asLong()).isEqualTo(994800L);
            assertThat(body.path("appliedPromotion").path("type").asString()).isEqualTo("FULL_REDUCTION");
        }

        @Test
        void addUpdateAndRemoveAnItem() throws Exception {
            stubCart();
            login();
            get("/auth/me");

            Response added = post("/cart/items", "{\"skuId\":\"" + SKU_ID + "\",\"quantity\":1}");
            assertThat(added.status()).isEqualTo(200);
            assertThat(STUB.lastRequest(DownstreamClients.CART).path()).isEqualTo("/api/v1/cart/items");

            Response updated = put("/cart/items/" + SKU_ID, "{\"quantity\":3}");
            assertThat(updated.status()).isEqualTo(200);
            assertThat(STUB.lastRequest(DownstreamClients.CART).path()).isEqualTo("/api/v1/cart/items/" + SKU_ID);

            Response removed = delete("/cart/items/" + SKU_ID);
            assertThat(removed.status()).isEqualTo(200);
        }

        @Test
        void clearCart() throws Exception {
            stubCart();
            login();
            get("/auth/me");

            Response response = delete("/cart");

            assertThat(response.status()).isEqualTo(204);
        }

        @Test
        void checkoutCombinesCartAddressesAndCoupons() throws Exception {
            stubCart();
            stubAccount();
            STUB.respond(DownstreamClients.PROMOTION, "GET", "/api/v1/users/me/coupons", StubResponse.json(200, """
                    {"items":[{"id":"aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1","templateId":"aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2",
                               "code":"WELCOME50","name":"Welcome coupon","type":"FIXED_OFF","thresholdCents":20000,
                               "discountCents":5000,"discountPercent":null,"userId":"44444444-4444-4444-8444-444444444444",
                               "status":"AVAILABLE","orderId":null,"claimedAt":"2026-01-01T00:00:00Z","reservedAt":null,
                               "usedAt":null,"expiresAt":"2030-01-01T00:00:00Z"}],
                     "page":0,"size":100,"totalElements":1,"totalPages":1}
                    """));
            login();

            Response response = get("/checkout?couponCode=WELCOME50");

            assertThat(response.status()).isEqualTo(200);
            JsonNode body = json(response);
            assertThat(body.path("cart").path("items")).hasSize(1);
            assertThat(body.path("addresses")).hasSize(1);
            assertThat(body.path("defaultAddressId").asString()).isEqualTo(ADDRESS_ID.toString());
            assertThat(body.path("coupons")).hasSize(1);
            DownstreamStub.RecordedRequest calculation = STUB.requests(DownstreamClients.PROMOTION).stream()
                    .filter(request -> request.path().equals("/api/v1/promotions/calculate"))
                    .findFirst()
                    .orElseThrow();
            assertThat(calculation.body()).contains("WELCOME50");
        }

        @Test
        void accessTokenIsForwardedToTheDownstreamServices() throws Exception {
            stubCart();
            login();

            get("/cart");

            assertThat(STUB.lastRequest(DownstreamClients.CART).header("authorization"))
                    .isEqualTo("Bearer " + DownstreamStub.ACCESS_TOKEN);
            assertThat(STUB.lastRequest(DownstreamClients.PROMOTION).header("authorization"))
                    .isEqualTo("Bearer " + DownstreamStub.ACCESS_TOKEN);
        }
    }

    // ---------------------------------------------------------------- orders

    @Nested
    class Orders {

        @Test
        void createOrderFromTheCart() throws Exception {
            stubCart();
            stubOrderCreation();
            login();
            get("/auth/me");

            Response response = post("/orders", "{\"addressId\":\"" + ADDRESS_ID + "\",\"remark\":\"please hurry\"}",
                    UUID.randomUUID().toString());

            assertThat(response.status()).isEqualTo(201);
            JsonNode body = json(response);
            assertThat(body.path("orderId").asString()).isEqualTo(ORDER_ID.toString());
            assertThat(body.path("status").asString()).isEqualTo("PENDING");
            assertThat(body.path("payment").isNull()).isTrue();
            assertThat(body.path("shipment").isNull()).isTrue();
            DownstreamStub.RecordedRequest orderRequest = STUB.lastRequest(DownstreamClients.ORDER);
            assertThat(orderRequest.header("idempotency-key")).isNotBlank();
            assertThat(orderRequest.body()).contains(SKU_ID.toString());
            assertThat(orderRequest.body()).contains("please hurry");
        }

        @Test
        void createOrderWithAnEmptyCartFails() throws Exception {
            STUB.respond(DownstreamClients.CART, "GET", "/api/v1/cart",
                    StubResponse.json(200, "{\"items\":[],\"itemCount\":0,\"updatedAt\":null}"));
            login();
            get("/auth/me");

            Response response = post("/orders", "{\"addressId\":\"" + ADDRESS_ID + "\"}", UUID.randomUUID().toString());

            assertThat(response.status()).isEqualTo(400);
            assertThat(json(response).path("code").asString()).isEqualTo("CART_EMPTY");
        }

        @Test
        void createOrderWithoutIdempotencyKeyIsRejected() throws Exception {
            stubCart();
            login();
            get("/auth/me");

            Response response = post("/orders", "{\"addressId\":\"" + ADDRESS_ID + "\"}");

            assertThat(response.status()).isEqualTo(400);
            assertThat(json(response).path("code").asString()).isEqualTo("VALIDATION_ERROR");
        }

        @Test
        void orderListIsForwarded() throws Exception {
            STUB.respond(DownstreamClients.ORDER, "GET", "/api/v1/orders", StubResponse.json(200, """
                    {"items":[{"orderId":"66666666-6666-4666-8666-666666666601","orderNo":"ORD20260101ABCDEF",
                               "userId":"44444444-4444-4444-8444-444444444444","status":"PAID","items":[],
                               "itemsTotalCents":999800,"promotionDiscountCents":5000,"couponDiscountCents":0,
                               "discountTotalCents":5000,"payableCents":994800,"currency":"CNY","couponCode":null,
                               "expiresAt":"2026-01-01T00:30:00Z","createdAt":"2026-01-01T00:00:00Z"}],
                     "page":0,"size":20,"totalElements":1,"totalPages":1}
                    """));
            login();

            Response response = get("/orders?page=0&size=20&status=PAID");

            assertThat(response.status()).isEqualTo(200);
            assertThat(json(response).path("items")).hasSize(1);
            assertThat(STUB.lastRequest(DownstreamClients.ORDER).query()).contains("status=PAID");
        }

        @Test
        void orderDetailAddsPaymentAndShipment() throws Exception {
            stubOrder();
            login();

            Response response = get("/orders/" + ORDER_ID);

            assertThat(response.status()).isEqualTo(200);
            JsonNode body = json(response);
            assertThat(body.path("orderId").asString()).isEqualTo(ORDER_ID.toString());
            assertThat(body.path("payment").path("paymentId").asString()).isEqualTo(PAYMENT_ID.toString());
            assertThat(body.path("shipment").path("shipmentId").asString()).isEqualTo(SHIPMENT_ID.toString());
        }

        @Test
        void orderWithoutShipmentStillAnswers() throws Exception {
            stubOrder();
            STUB.respond(DownstreamClients.SHIPPING, "GET", "/api/v1/shipments/order/" + ORDER_ID,
                    StubResponse.problem(404, "SHIPMENT_NOT_FOUND", "No shipment"));
            login();

            Response response = get("/orders/" + ORDER_ID);

            assertThat(response.status()).isEqualTo(200);
            assertThat(json(response).path("shipment").isNull()).isTrue();
        }

        @Test
        void cancelOrder() throws Exception {
            stubOrder();
            login();
            get("/auth/me");

            Response response = post("/orders/" + ORDER_ID + "/cancel", "{\"reason\":\"changed my mind\"}");

            assertThat(response.status()).isEqualTo(200);
            assertThat(STUB.lastRequest(DownstreamClients.ORDER).body()).contains("changed my mind");
        }

        @Test
        void payReturnsTheCashierUrl() throws Exception {
            stubOrder();
            login();

            Response response = post("/orders/" + ORDER_ID + "/pay", null);

            assertThat(response.status()).isEqualTo(201);
            JsonNode body = json(response);
            assertThat(body.path("paymentId").asString()).isEqualTo(PAYMENT_ID.toString());
            assertThat(body.path("cashierUrl").asString()).isEqualTo(PUBLIC_BASE_URL + "/pay/" + PAYMENT_ID);
        }
    }

    // ---------------------------------------------------------------- payments

    @Nested
    class Payments {

        @Test
        void paymentIsReadable() throws Exception {
            stubPayment();
            login();

            Response response = get("/payments/" + PAYMENT_ID);

            assertThat(response.status()).isEqualTo(200);
            assertThat(json(response).path("status").asString()).isEqualTo("PENDING");
            assertThat(json(response).path("cashierUrl").asString())
                    .isEqualTo(PUBLIC_BASE_URL + "/pay/" + PAYMENT_ID);
        }

        @Test
        void simulateDrivesTheCashier() throws Exception {
            stubPayment();
            login();
            get("/auth/me");

            Response response = post("/payments/" + PAYMENT_ID + "/simulate", "{\"outcome\":\"SUCCESS\"}");

            assertThat(response.status()).isEqualTo(200);
            assertThat(json(response).path("status").asString()).isEqualTo("SUCCEEDED");
            assertThat(STUB.lastRequest(DownstreamClients.PAYMENT).body()).contains("SUCCESS");
        }

        @Test
        void simulateWithAnUnknownOutcomeIsRejected() throws Exception {
            stubPayment();
            login();
            get("/auth/me");

            Response response = post("/payments/" + PAYMENT_ID + "/simulate", "{\"outcome\":\"MAYBE\"}");

            assertThat(response.status()).isEqualTo(400);
            assertThat(json(response).path("code").asString()).isEqualTo("VALIDATION_ERROR");
        }
    }

    // ---------------------------------------------------------------- account

    @Nested
    class Account {

        @Test
        void profileIsReadableAndUpdatable() throws Exception {
            stubAccount();
            login();

            Response profile = get("/account/profile");
            assertThat(profile.status()).isEqualTo(200);
            assertThat(json(profile).path("email").asString()).isEqualTo("alice@example.com");

            Response updated = put("/account/profile", "{\"displayName\":\"Alice E.\",\"phone\":\"13800000000\"}");
            assertThat(updated.status()).isEqualTo(200);
            assertThat(STUB.lastRequest(DownstreamClients.USER).body()).contains("Alice E.");
        }

        @Test
        void addressesCanBeManaged() throws Exception {
            stubAccount();
            login();
            get("/auth/me");

            assertThat(get("/account/addresses").status()).isEqualTo(200);

            Response created = post("/account/addresses", """
                    {"recipientName":"Alice","phone":"13800000000","province":"Zhejiang","city":"Hangzhou",
                     "district":"Xihu","detail":"1 Road","postalCode":"310000","isDefault":true}
                    """);
            assertThat(created.status()).isEqualTo(201);

            Response updated = put("/account/addresses/" + ADDRESS_ID, """
                    {"recipientName":"Alice","phone":"13800000000","province":"Zhejiang","city":"Hangzhou",
                     "district":"Xihu","detail":"2 Road","postalCode":"310000","isDefault":true}
                    """);
            assertThat(updated.status()).isEqualTo(200);

            assertThat(delete("/account/addresses/" + ADDRESS_ID).status()).isEqualTo(204);
            assertThat(post("/account/addresses/" + ADDRESS_ID + "/default", null).status()).isEqualTo(204);
        }

        @Test
        void couponsCanBeListedAndClaimed() throws Exception {
            STUB.respond(DownstreamClients.PROMOTION, "GET", "/api/v1/users/me/coupons", StubResponse.json(200, """
                    {"items":[{"id":"aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1","templateId":"aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2",
                               "code":"WELCOME50","name":"Welcome coupon","type":"FIXED_OFF","thresholdCents":20000,
                               "discountCents":5000,"discountPercent":null,"userId":"44444444-4444-4444-8444-444444444444",
                               "status":"AVAILABLE","orderId":null,"claimedAt":"2026-01-01T00:00:00Z","reservedAt":null,
                               "usedAt":null,"expiresAt":"2030-01-01T00:00:00Z"}],
                     "page":0,"size":100,"totalElements":1,"totalPages":1}
                    """));
            STUB.respond(DownstreamClients.PROMOTION, "POST", "/api/v1/promotions/coupons/claim", StubResponse.json(201, """
                    {"id":"aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa1","templateId":"aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaa2",
                     "code":"WELCOME50","name":"Welcome coupon","type":"FIXED_OFF","thresholdCents":20000,
                     "discountCents":5000,"discountPercent":null,"userId":"44444444-4444-4444-8444-444444444444",
                     "status":"AVAILABLE","orderId":null,"claimedAt":"2026-01-01T00:00:00Z","reservedAt":null,
                     "usedAt":null,"expiresAt":"2030-01-01T00:00:00Z"}
                    """));
            login();
            get("/auth/me");

            Response listed = get("/account/coupons?status=AVAILABLE");
            assertThat(listed.status()).isEqualTo(200);
            assertThat(json(listed)).hasSize(1);

            Response claimed = post("/coupons/claim", "{\"code\":\"WELCOME50\"}");
            assertThat(claimed.status()).isEqualTo(201);
            assertThat(json(claimed).path("code").asString()).isEqualTo("WELCOME50");
        }

        @Test
        void unknownCouponStatusIsRejected() throws Exception {
            login();

            Response response = get("/account/coupons?status=GIFTED");

            assertThat(response.status()).isEqualTo(400);
            assertThat(json(response).path("code").asString()).isEqualTo("VALIDATION_ERROR");
        }
    }

    // ---------------------------------------------------------------- notifications

    @Nested
    class Notifications {

        @Test
        void notificationsCanBeListedAndRead() throws Exception {
            stubNotifications();
            login();
            get("/auth/me");

            Response listed = get("/notifications?page=0&size=20&unreadOnly=true");
            assertThat(listed.status()).isEqualTo(200);
            assertThat(json(listed).path("items")).hasSize(1);
            assertThat(STUB.lastRequest(DownstreamClients.NOTIFICATION).query()).contains("unreadOnly=true");

            assertThat(get("/notifications/unread-count").status()).isEqualTo(200);
            assertThat(post("/notifications/" + NOTIFICATION_ID + "/read", null).status()).isEqualTo(204);
            assertThat(post("/notifications:read-all", null).status()).isEqualTo(204);
            assertThat(STUB.lastRequest(DownstreamClients.NOTIFICATION).path())
                    .isEqualTo("/api/v1/notifications:read-all");
        }
    }

    // ---------------------------------------------------------------- stubs

    private void stubCatalogue() {
        STUB.respond(DownstreamClients.PRODUCT, "GET", "/api/v1/categories", StubResponse.json(200, """
                [{"id":"11111111-1111-4111-8111-111111111101","name":"digital","slug":"digital","sortOrder":10,
                  "children":[]}]
                """));
        STUB.respond(DownstreamClients.PRODUCT, "GET", "/api/v1/products", StubResponse.json(200, """
                {"items":[{"productId":"22222222-2222-4222-8222-222222222201","title":"Phone X1","subtitle":null,
                           "categoryId":"11111111-1111-4111-8111-111111111101","categoryName":"digital",
                           "mainImageUrl":null,"status":"ACTIVE","createdAt":"2026-01-01T00:00:00Z"}],
                 "page":0,"size":20,"totalElements":1,"totalPages":1}
                """));
        STUB.respond(DownstreamClients.PRODUCT, "GET", "/api/v1/products/" + PRODUCT_ID, StubResponse.json(200, """
                {"productId":"22222222-2222-4222-8222-222222222201","title":"Phone X1","subtitle":null,
                 "description":"A phone","categoryId":"11111111-1111-4111-8111-111111111101","categoryName":"digital",
                 "status":"ACTIVE","images":[],
                 "skus":[{"skuId":"33333333-3333-4333-8333-333333333301","productId":"22222222-2222-4222-8222-222222222201",
                          "skuCode":"X1-BLK-256","specs":{"color":"black"},"status":"ACTIVE",
                          "createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z"}],
                 "createdAt":"2026-01-01T00:00:00Z","updatedAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.PRODUCT, "POST", "/api/v1/products/summaries", StubResponse.json(200, """
                [{"skuId":"33333333-3333-4333-8333-333333333301","productId":"22222222-2222-4222-8222-222222222201",
                  "productTitle":"Phone X1","skuCode":"X1-BLK-256","specs":{"color":"black"},"imageUrl":null,
                  "productStatus":"ACTIVE","skuStatus":"ACTIVE"}]
                """));
        STUB.respond(DownstreamClients.PRICING, "POST", "/api/v1/prices/skus:batch", StubResponse.json(200, """
                [{"skuId":"33333333-3333-4333-8333-333333333301","priceCents":499900,"currency":"CNY",
                  "updatedAt":"2026-01-01T00:00:00Z"}]
                """));
        STUB.respond(DownstreamClients.INVENTORY, "POST", "/api/v1/inventory/skus:batch", StubResponse.json(200, """
                [{"skuId":"33333333-3333-4333-8333-333333333301","availableQty":50,"reservedQty":0,"inStock":true,
                  "updatedAt":"2026-01-01T00:00:00Z"}]
                """));
    }

    private void stubCart() {
        stubCatalogue();
        STUB.respond(DownstreamClients.CART, "GET", "/api/v1/cart", StubResponse.json(200, """
                {"items":[{"skuId":"33333333-3333-4333-8333-333333333301","quantity":2,
                           "addedAt":"2026-01-01T00:00:00Z"}],"itemCount":2,"updatedAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.CART, "POST", "/api/v1/cart/items", StubResponse.json(200, """
                {"items":[{"skuId":"33333333-3333-4333-8333-333333333301","quantity":1,
                           "addedAt":"2026-01-01T00:00:00Z"}],"itemCount":1,"updatedAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.CART, "PUT", "/api/v1/cart/items/" + SKU_ID, StubResponse.json(200, """
                {"items":[{"skuId":"33333333-3333-4333-8333-333333333301","quantity":3,
                           "addedAt":"2026-01-01T00:00:00Z"}],"itemCount":3,"updatedAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.CART, "DELETE", "/api/v1/cart/items/" + SKU_ID, StubResponse.json(200, """
                {"items":[],"itemCount":0,"updatedAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.CART, "DELETE", "/api/v1/cart", StubResponse.noContent());
        STUB.respond(DownstreamClients.PROMOTION, "POST", "/api/v1/promotions/calculate", StubResponse.json(200, """
                {"items":[{"skuId":"33333333-3333-4333-8333-333333333301","quantity":2,"unitPriceCents":499900,
                           "lineTotalCents":999800,"lineDiscountCents":5000,"linePayableCents":994800}],
                 "subtotalCents":999800,"promotionDiscountCents":5000,"couponDiscountCents":0,
                 "discountTotalCents":5000,"payableCents":994800,"currency":"CNY",
                 "appliedPromotion":{"promotionId":"bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbb1","name":"Full reduction",
                                     "type":"FULL_REDUCTION","discountCents":5000},
                 "appliedCoupon":null}
                """));
    }

    private void stubAccount() {
        STUB.respond(DownstreamClients.USER, "GET", "/api/v1/users/me", StubResponse.json(200, """
                {"userId":"44444444-4444-4444-8444-444444444444","email":"alice@example.com",
                 "displayName":"Alice Example","phone":null,"status":"ACTIVE","createdAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.USER, "PUT", "/api/v1/users/me", StubResponse.json(200, """
                {"userId":"44444444-4444-4444-8444-444444444444","email":"alice@example.com",
                 "displayName":"Alice E.","phone":"13800000000","status":"ACTIVE","createdAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.USER, "GET", "/api/v1/users/me/addresses", StubResponse.json(200, """
                [{"id":"55555555-5555-4555-8555-555555555501","recipientName":"Alice","phone":"13800000000",
                  "province":"Zhejiang","city":"Hangzhou","district":"Xihu","detail":"1 Road","postalCode":"310000",
                  "isDefault":true,"createdAt":"2026-01-01T00:00:00Z"}]
                """));
        STUB.respond(DownstreamClients.USER, "POST", "/api/v1/users/me/addresses", StubResponse.json(201, """
                {"id":"55555555-5555-4555-8555-555555555501","recipientName":"Alice","phone":"13800000000",
                 "province":"Zhejiang","city":"Hangzhou","district":"Xihu","detail":"1 Road","postalCode":"310000",
                 "isDefault":true,"createdAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.USER, "PUT", "/api/v1/users/me/addresses/" + ADDRESS_ID,
                StubResponse.json(200, """
                {"id":"55555555-5555-4555-8555-555555555501","recipientName":"Alice","phone":"13800000000",
                 "province":"Zhejiang","city":"Hangzhou","district":"Xihu","detail":"2 Road","postalCode":"310000",
                 "isDefault":true,"createdAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.USER, "DELETE", "/api/v1/users/me/addresses/" + ADDRESS_ID,
                StubResponse.noContent());
        STUB.respond(DownstreamClients.USER, "POST", "/api/v1/users/me/addresses/" + ADDRESS_ID + "/default",
                StubResponse.noContent());
    }

    private static String order() {
        return """
                {"orderId":"66666666-6666-4666-8666-666666666601","orderNo":"ORD20260101ABCDEF",
                 "userId":"44444444-4444-4444-8444-444444444444","status":"PENDING",
                 "items":[{"skuId":"33333333-3333-4333-8333-333333333301","productId":"22222222-2222-4222-8222-222222222201",
                           "productTitle":"Phone X1","skuCode":"X1-BLK-256","specs":{"color":"black"},"imageUrl":null,
                           "unitPriceCents":499900,"quantity":2,"lineDiscountCents":5000,"linePayableCents":994800}],
                 "itemsTotalCents":999800,"promotionDiscountCents":5000,"couponDiscountCents":0,
                 "discountTotalCents":5000,"payableCents":994800,"currency":"CNY","couponCode":null,
                 "expiresAt":"2026-01-01T00:30:00Z","createdAt":"2026-01-01T00:00:00Z","paymentId":null,
                 "shippingAddress":{"recipientName":"Alice","phone":"13800000000","province":"Zhejiang",
                                    "city":"Hangzhou","district":"Xihu","detail":"1 Road","postalCode":"310000"},
                 "remark":"please hurry","cancelReason":null,"paidAt":null,"shippedAt":null,"completedAt":null,
                 "cancelledAt":null,"refundedAt":null,"updatedAt":"2026-01-01T00:00:00Z",
                 "statusHistory":[{"fromStatus":null,"toStatus":"PENDING","reason":null,
                                   "createdAt":"2026-01-01T00:00:00Z"}]}
                """;
    }

    private void stubOrderCreation() {
        STUB.respond(DownstreamClients.ORDER, "POST", "/api/v1/orders", StubResponse.json(201, order()));
        STUB.respond(DownstreamClients.PAYMENT, "GET", "/api/v1/payments/order/" + ORDER_ID,
                StubResponse.json(200, "[]"));
        STUB.respond(DownstreamClients.SHIPPING, "GET", "/api/v1/shipments/order/" + ORDER_ID,
                StubResponse.problem(404, "SHIPMENT_NOT_FOUND", "No shipment yet"));
    }

    private void stubOrder() {
        String order = order();
        STUB.respond(DownstreamClients.ORDER, "POST", "/api/v1/orders", StubResponse.json(201, order));
        STUB.respond(DownstreamClients.ORDER, "GET", "/api/v1/orders/" + ORDER_ID, StubResponse.json(200, order));
        STUB.respond(DownstreamClients.ORDER, "POST", "/api/v1/orders/" + ORDER_ID + "/cancel",
                StubResponse.json(200, order));
        STUB.respond(DownstreamClients.PAYMENT, "GET", "/api/v1/payments/order/" + ORDER_ID, StubResponse.json(200, """
                [{"paymentId":"77777777-7777-4777-8777-777777777701","orderId":"66666666-6666-4666-8666-666666666601",
                  "userId":"44444444-4444-4444-8444-444444444444","amountCents":994800,"currency":"CNY",
                  "method":"SIMULATED","status":"PENDING","attemptNo":1,"cashierPath":"/pay/77777777-7777-4777-8777-777777777701",
                  "expiresAt":"2026-01-01T00:15:00Z","completedAt":null,"createdAt":"2026-01-01T00:00:00Z"}]
                """));
        STUB.respond(DownstreamClients.SHIPPING, "GET", "/api/v1/shipments/order/" + ORDER_ID, StubResponse.json(200, """
                {"shipmentId":"88888888-8888-4888-8888-888888888801","orderId":"66666666-6666-4666-8666-666666666601",
                 "userId":"44444444-4444-4444-8444-444444444444","status":"PREPARING","carrier":null,"trackingNo":null,
                 "address":{"recipientName":"Alice","phone":"13800000000","province":"Zhejiang","city":"Hangzhou",
                            "district":"Xihu","detail":"1 Road","postalCode":"310000"},
                 "items":[{"skuId":"33333333-3333-4333-8333-333333333301","productTitle":"Phone X1",
                           "skuCode":"X1-BLK-256","imageUrl":null,"quantity":2}],
                 "dispatchedAt":null,"deliveredAt":null,"createdAt":"2026-01-01T00:00:00Z",
                 "updatedAt":"2026-01-01T00:00:00Z"}
                """));
        stubPayment();
    }

    private void stubPayment() {
        STUB.respond(DownstreamClients.PAYMENT, "POST", "/api/v1/payments", StubResponse.json(201, """
                {"paymentId":"77777777-7777-4777-8777-777777777701","orderId":"66666666-6666-4666-8666-666666666601",
                 "userId":"44444444-4444-4444-8444-444444444444","amountCents":994800,"currency":"CNY",
                 "method":"SIMULATED","status":"PENDING","attemptNo":1,"cashierPath":"/pay/77777777-7777-4777-8777-777777777701",
                 "expiresAt":"2026-01-01T00:15:00Z","completedAt":null,"createdAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.PAYMENT, "GET", "/api/v1/payments/" + PAYMENT_ID, StubResponse.json(200, """
                {"paymentId":"77777777-7777-4777-8777-777777777701","orderId":"66666666-6666-4666-8666-666666666601",
                 "userId":"44444444-4444-4444-8444-444444444444","amountCents":994800,"currency":"CNY",
                 "method":"SIMULATED","status":"PENDING","attemptNo":1,"cashierPath":"/pay/77777777-7777-4777-8777-777777777701",
                 "expiresAt":"2026-01-01T00:15:00Z","completedAt":null,"createdAt":"2026-01-01T00:00:00Z"}
                """));
        STUB.respond(DownstreamClients.PAYMENT, "POST", "/api/v1/payments/" + PAYMENT_ID + "/simulate",
                StubResponse.json(200, """
                {"paymentId":"77777777-7777-4777-8777-777777777701","orderId":"66666666-6666-4666-8666-666666666601",
                 "userId":"44444444-4444-4444-8444-444444444444","amountCents":994800,"currency":"CNY",
                 "method":"SIMULATED","status":"SUCCEEDED","attemptNo":1,"cashierPath":"/pay/77777777-7777-4777-8777-777777777701",
                 "expiresAt":"2026-01-01T00:15:00Z","completedAt":"2026-01-01T00:05:00Z",
                 "createdAt":"2026-01-01T00:00:00Z"}
                """));
    }

    private void stubNotifications() {
        STUB.respond(DownstreamClients.NOTIFICATION, "GET", "/api/v1/notifications", StubResponse.json(200, """
                {"items":[{"notificationId":"99999999-9999-4999-8999-999999999901",
                           "userId":"44444444-4444-4444-8444-444444444444","type":"ORDER_CREATED",
                           "title":"Order created","body":"Your order was created","payload":{"orderId":"66666666-6666-4666-8666-666666666601"},
                           "readAt":null,"createdAt":"2026-01-01T00:00:00Z"}],
                 "page":0,"size":20,"totalElements":1,"totalPages":1}
                """));
        STUB.respond(DownstreamClients.NOTIFICATION, "GET", "/api/v1/notifications/unread-count",
                StubResponse.json(200, "{\"count\":1}"));
        STUB.respond(DownstreamClients.NOTIFICATION, "POST", "/api/v1/notifications/" + NOTIFICATION_ID + "/read",
                StubResponse.noContent());
        STUB.respond(DownstreamClients.NOTIFICATION, "POST", "/api/v1/notifications:read-all",
                StubResponse.noContent());
    }

    // ---------------------------------------------------------------- http helpers

    private void login() throws Exception {
        Response start = get("/oauth2/authorization/keycloak");
        assertThat(start.status()).isEqualTo(302);
        Response callback = followAuthorization(start.headers().firstValue("Location").orElseThrow());
        assertThat(callback.status()).isEqualTo(302);
        assertThat(cookies).as("cookies after the login").containsKey("ECOM_SESSION").containsKey("XSRF-TOKEN");
    }

    /** Plays the browser: calls the authorization endpoint and then the callback of the BFF. */
    private Response followAuthorization(String authorizationUri) throws Exception {
        HttpRequest authorizationRequest = HttpRequest.newBuilder(URI.create(authorizationUri)).GET().build();
        HttpResponse<String> authorizationResponse =
                httpClient.send(authorizationRequest, HttpResponse.BodyHandlers.ofString());
        String callback = authorizationResponse.headers().firstValue("Location").orElseThrow();
        URI callbackUri = URI.create(callback);
        Map<String, String> parameters = DownstreamStub.queryParameters(callbackUri.getRawQuery());
        return get(CALLBACK_PATH + "?code=" + URLEncoder.encode(parameters.get("code"), StandardCharsets.UTF_8)
                + "&state=" + URLEncoder.encode(parameters.get("state"), StandardCharsets.UTF_8));
    }

    private Response get(String path) throws Exception {
        return send(request(path).GET());
    }

    private Response post(String path, String json) throws Exception {
        return post(path, json, null);
    }

    private Response post(String path, String json, String idempotencyKey) throws Exception {
        HttpRequest.Builder builder = request(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json == null ? "" : json));
        if (idempotencyKey != null) {
            builder.header("Idempotency-Key", idempotencyKey);
        }
        withCsrf(builder);
        return send(builder);
    }

    private Response put(String path, String json) throws Exception {
        HttpRequest.Builder builder = request(path)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json == null ? "" : json));
        withCsrf(builder);
        return send(builder);
    }

    private Response delete(String path) throws Exception {
        HttpRequest.Builder builder = request(path).DELETE();
        withCsrf(builder);
        return send(builder);
    }

    private HttpRequest.Builder request(String path) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + CONTEXT_PATH + path));
        if (!cookies.isEmpty()) {
            String header = cookies.entrySet().stream()
                    .map(entry -> entry.getKey() + "=" + entry.getValue())
                    .collect(Collectors.joining("; "));
            builder.header("Cookie", header);
        }
        return builder;
    }

    private void withCsrf(HttpRequest.Builder builder) {
        String token = cookies.get("XSRF-TOKEN");
        if (token != null) {
            builder.header("X-XSRF-TOKEN", token);
        }
    }

    private Response send(HttpRequest.Builder builder) throws Exception {
        return send(builder.build());
    }

    private Response send(HttpRequest request) throws Exception {
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        storeCookies(response.headers());
        return new Response(response.statusCode(), response.headers(), response.body());
    }

    private void storeCookies(HttpHeaders headers) {
        for (String setCookie : headers.allValues("Set-Cookie")) {
            String pair = setCookie.split(";", 2)[0];
            int separator = pair.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            String name = pair.substring(0, separator).trim();
            String value = pair.substring(separator + 1).trim();
            if (value.isEmpty()) {
                cookies.remove(name);
            } else {
                cookies.put(name, value);
            }
        }
    }

    private JsonNode json(Response response) {
        return objectMapper.readTree(response.body());
    }

    private record Response(int status, HttpHeaders headers, String body) {
    }
}
