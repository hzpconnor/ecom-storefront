package com.xinxi.ecom.shopbff.support;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Stub of Keycloak and of the ten business services for the integration test.
 *
 * <p>Every downstream call of the BFF is a real HTTP call to this server, so the Feign contracts,
 * the JSON mapping, the token propagation and the error translation are exercised end to end. The
 * Keycloak part behaves like a real authorization code flow: the authorization endpoint answers
 * with a redirect to the callback of the BFF and the token endpoint returns an id token signed with
 * a key published by the JWKS endpoint.
 */
public class DownstreamStub implements AutoCloseable {

    public static final String AUTHORIZATION_CODE = "test-authorization-code";
    public static final String ACCESS_TOKEN = "test-access-token";
    public static final String REFRESH_TOKEN = "test-refresh-token";

    private static final String KEY_ID = "shop-bff-it-key";

    private final HttpServer server;
    private final Map<String, StubHandler> handlers = new ConcurrentHashMap<>();
    private final List<RecordedRequest> requests = new CopyOnWriteArrayList<>();
    private final AtomicReference<AuthorizationRequest> authorizationRequest = new AtomicReference<>();
    private final RSAKey rsaKey;

    private volatile String issuer = "http://localhost/realms/ecom";
    private volatile String clientId = "ecom-shop-bff";
    private volatile UUID userId = UUID.randomUUID();
    private volatile String email = "alice@example.com";
    private volatile String displayName = "Alice Example";
    private volatile List<String> roles = List.of("customer");
    private volatile boolean realmRolesInIdToken = true;
    private volatile boolean jwtAccessToken = false;

    private DownstreamStub(HttpServer server, RSAKey rsaKey) {
        this.server = server;
        this.rsaKey = rsaKey;
    }

    public static DownstreamStub start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            RSAKey rsaKey = new RSAKeyGenerator(2048)
                    .keyUse(KeyUse.SIGNATURE)
                    .keyID(KEY_ID)
                    .generate();
            DownstreamStub stub = new DownstreamStub(server, rsaKey);
            server.createContext("/", stub::handle);
            server.setExecutor(Executors.newFixedThreadPool(8));
            server.start();
            stub.registerKeycloak();
            return stub;
        } catch (Exception e) {
            throw new IllegalStateException("Cannot start the downstream stub", e);
        }
    }

    public String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public String serviceUrl(String service) {
        return baseUrl() + "/" + service;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public void setUser(UUID userId, String email, String displayName, List<String> roles) {
        this.userId = userId;
        this.email = email;
        this.displayName = displayName;
        this.roles = List.copyOf(roles);
    }

    /** Keycloak puts the realm roles into the id token only for some client configurations. */
    public void setRealmRolesInIdToken(boolean realmRolesInIdToken) {
        this.realmRolesInIdToken = realmRolesInIdToken;
    }

    /** Answers with a signed JWT access token instead of an opaque one. */
    public void setJwtAccessToken(boolean jwtAccessToken) {
        this.jwtAccessToken = jwtAccessToken;
    }

    public AuthorizationRequest lastAuthorizationRequest() {
        return authorizationRequest.get();
    }

    public void respond(String service, String method, String path, StubResponse response) {
        handlers.put(key(service, method, path), request -> response);
    }

    public void handle(String service, String method, String path, StubHandler handler) {
        handlers.put(key(service, method, path), handler);
    }

    public void clearRoutes() {
        handlers.clear();
        registerKeycloak();
    }

    public void clearRequests() {
        requests.clear();
    }

    public List<RecordedRequest> requests() {
        return List.copyOf(requests);
    }

    public List<RecordedRequest> requests(String service) {
        return requests.stream().filter(request -> request.service().equals(service)).toList();
    }

    public RecordedRequest lastRequest(String service) {
        List<RecordedRequest> serviceRequests = requests(service);
        return serviceRequests.isEmpty() ? null : serviceRequests.get(serviceRequests.size() - 1);
    }

    @Override
    public void close() {
        server.stop(0);
    }

    private void registerKeycloak() {
        handle("keycloak", "GET", "/realms/ecom/protocol/openid-connect/auth", request -> {
            Map<String, String> parameters = queryParameters(request.query());
            authorizationRequest.set(new AuthorizationRequest(parameters.get("client_id"),
                    parameters.get("redirect_uri"), parameters.get("state"), parameters.get("nonce")));
            String location = parameters.get("redirect_uri") + "?code=" + AUTHORIZATION_CODE + "&state="
                    + URLEncoder.encode(String.valueOf(parameters.get("state")), StandardCharsets.UTF_8);
            return StubResponse.redirect(location);
        });
        handle("keycloak", "POST", "/realms/ecom/protocol/openid-connect/token",
                request -> StubResponse.json(200, tokenResponse()));
        handle("keycloak", "GET", "/realms/ecom/protocol/openid-connect/userinfo",
                request -> StubResponse.json(200, userInfo()));
        handle("keycloak", "GET", "/realms/ecom/protocol/openid-connect/certs",
                request -> StubResponse.json(200, new JWKSet(rsaKey.toPublicJWK()).toString()));
    }

    private String tokenResponse() {
        String idToken = idToken();
        String accessToken = jwtAccessToken ? signedToken(true) : ACCESS_TOKEN;
        return "{"
                + "\"access_token\":\"" + accessToken + "\","
                + "\"token_type\":\"Bearer\","
                + "\"expires_in\":900,"
                + "\"refresh_token\":\"" + REFRESH_TOKEN + "\","
                + "\"scope\":\"openid profile email\","
                + "\"id_token\":\"" + idToken + "\""
                + "}";
    }

    private String idToken() {
        return signedToken(false);
    }

    private String signedToken(boolean accessToken) {
        try {
            Instant now = Instant.now();
            JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                    .issuer(issuer)
                    .subject(userId.toString())
                    .audience(accessToken ? "account" : clientId)
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(now.plusSeconds(900)))
                    .claim("email", email)
                    .claim("email_verified", Boolean.TRUE)
                    .claim("name", displayName)
                    .claim("preferred_username", email);
            if (accessToken || realmRolesInIdToken) {
                claims.claim("realm_access", Map.of("roles", roles));
            }
            if (!accessToken) {
                AuthorizationRequest request = authorizationRequest.get();
                if (request != null && request.nonce() != null) {
                    claims.claim("nonce", request.nonce());
                }
            }
            SignedJWT signed = new SignedJWT(
                    new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(KEY_ID).build(), claims.build());
            signed.sign(new RSASSASigner(rsaKey));
            return signed.serialize();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot sign the token", e);
        }
    }

    private String userInfo() {
        return "{"
                + "\"sub\":\"" + userId + "\","
                + "\"email\":\"" + email + "\","
                + "\"email_verified\":true,"
                + "\"name\":\"" + displayName + "\","
                + "\"preferred_username\":\"" + email + "\""
                + "}";
    }

    private void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        String query = exchange.getRequestURI().getRawQuery();
        String method = exchange.getRequestMethod();
        String body = readBody(exchange);
        String[] segments = path.split("/", 3);
        String service = segments.length > 1 ? segments[1] : "";
        String servicePath = segments.length > 2 ? "/" + segments[2] : "/";
        Map<String, String> headers = new LinkedHashMap<>();
        exchange.getRequestHeaders().forEach((name, values) ->
                headers.put(name.toLowerCase(Locale.ROOT), values.isEmpty() ? "" : values.get(0)));
        RecordedRequest request = new RecordedRequest(service, method, servicePath, query, headers, body);
        requests.add(request);
        StubHandler handler = handlers.get(key(service, method, servicePath));
        StubResponse response = handler == null
                ? StubResponse.problem(404, "STUB_ROUTE_NOT_FOUND", "No stub for " + method + " " + path)
                : handler.handle(request);
        write(exchange, response);
    }

    private static void write(HttpExchange exchange, StubResponse response) throws IOException {
        byte[] payload = response.body() == null
                ? new byte[0]
                : response.body().getBytes(StandardCharsets.UTF_8);
        if (response.contentType() != null) {
            exchange.getResponseHeaders().set("Content-Type", response.contentType());
        }
        response.headers().forEach((name, value) -> exchange.getResponseHeaders().set(name, value));
        if (payload.length == 0) {
            exchange.sendResponseHeaders(response.status(), -1);
        } else {
            exchange.sendResponseHeaders(response.status(), payload.length);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(payload);
            }
        }
        exchange.close();
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody()) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String key(String service, String method, String path) {
        return service + " " + method + " " + path;
    }

    public static Map<String, String> queryParameters(String query) {
        Map<String, String> parameters = new LinkedHashMap<>();
        if (query == null || query.isBlank()) {
            return parameters;
        }
        for (String pair : query.split("&")) {
            int separator = pair.indexOf('=');
            if (separator < 0) {
                parameters.put(decode(pair), "");
            } else {
                parameters.put(decode(pair.substring(0, separator)), decode(pair.substring(separator + 1)));
            }
        }
        return parameters;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    /** Request received by the stub. */
    public record RecordedRequest(String service, String method, String path, String query,
            Map<String, String> headers, String body) {

        public String header(String name) {
            return headers.get(name.toLowerCase(Locale.ROOT));
        }

        public Map<String, String> queryParameters() {
            return DownstreamStub.queryParameters(query);
        }
    }

    /** Answer of the stub. */
    public record StubResponse(int status, String contentType, String body, Map<String, String> headers) {

        public static StubResponse json(int status, String body) {
            return new StubResponse(status, "application/json", body, Map.of());
        }

        public static StubResponse problem(int status, String code, String detail) {
            String body = "{"
                    + "\"type\":\"https://ecom.xinxi.space/problems/" + code + "\","
                    + "\"title\":\"" + code + "\","
                    + "\"status\":" + status + ","
                    + "\"detail\":\"" + detail + "\","
                    + "\"code\":\"" + code + "\""
                    + "}";
            return new StubResponse(status, "application/problem+json", body, Map.of());
        }

        public static StubResponse noContent() {
            return new StubResponse(204, null, null, Map.of());
        }

        public static StubResponse redirect(String location) {
            return new StubResponse(302, null, null, Map.of("Location", location));
        }
    }

    /** Handler of a stubbed route. */
    @FunctionalInterface
    public interface StubHandler {

        StubResponse handle(RecordedRequest request);
    }

    /** Authorization request the BFF sent to the authorization endpoint. */
    public record AuthorizationRequest(String clientId, String redirectUri, String state, String nonce) {
    }
}
