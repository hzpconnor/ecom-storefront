# ecom-storefront

Storefront of the e-commerce platform: the `shop-bff` aggregation service and the `web-shop` single
page application. Contracts live in `ecom-contracts` (`conventions.md`, `topology.md`, `domain.md`,
`api/shop-bff.yaml` and the service documents it references).

## shop-bff

Spring Boot 4 aggregation layer under the context path `/api/shop`.

- OIDC authorization code flow against the Keycloak client `ecom-shop-bff` with the fixed redirect
  URI `https://shop.xinxi.space/api/shop/login/oauth2/code/keycloak`; the session lives in Redis
  database 1 (namespace `ecom:session`, timeout 8 h) behind the cookie `ECOM_SESSION`
  (HttpOnly, Secure, SameSite=Lax, path `/`).
- CSRF protection with the readable cookie `XSRF-TOKEN` and the header `X-XSRF-TOKEN`, for anonymous
  requests as well; a failure is answered with 403 `CSRF_INVALID`.
- `Cache-Control: no-store` on every answer, `X-Request-Id` accepted, echoed and propagated to the
  downstream services.
- The access token of the authorized client of the session is forwarded to the services; the SPA
  never sees a token. Every downstream call is wrapped in a Resilience4j circuit breaker.
- Catalogue browsing and registration are anonymous, everything else needs a session and answers
  401 `UNAUTHORIZED` as problem+json.

Endpoints: `/auth/me`, `/auth/register`, `/logout`, `/home`, `/categories`, `/products`,
`/products/{productId}`, `/cart`, `/cart/items`, `/cart/items/{skuId}`, `/checkout`, `/orders`,
`/orders/{orderId}`, `/orders/{orderId}/cancel`, `/orders/{orderId}/pay`, `/payments/{paymentId}`,
`/payments/{paymentId}/simulate`, `/account/profile`, `/account/addresses`,
`/account/addresses/{addressId}`, `/account/addresses/{addressId}/default`, `/account/coupons`,
`/coupons/claim`, `/notifications`, `/notifications/unread-count`,
`/notifications/{notificationId}/read`, `/notifications:read-all`.

Configuration comes from environment variables, see `conventions.md` section 6. `SHOP_PUBLIC_BASE_URL`
(default `https://shop.xinxi.space`) builds the OIDC redirect URI, the post login redirect and the
cashier URL of a payment; the ten optional `<SERVICE>_URL` variables (for example `USER_SERVICE_URL`)
override the default `http://<service>.ecom-app.svc.cluster.local:8080` of a downstream client.

### Build, test, image

    mvn -B verify                      # unit tests (*Test) and the integration test (*IT)
    mvn -B package jib:buildTar -DskipTests
    sudo ctr -n k8s.io images import shop-bff/target/jib-image.tar
    sudo ctr -n k8s.io images rm docker.io/ecom/shop-bff:latest   # the tar also carries latest

`ShopBffIT` runs against embedded PostgreSQL, Kafka and Redis and a stub of Keycloak and of the ten
business services; the login is a real authorization code flow against that stub. The parent POM and
`ecom-commons` are resolved from the local Maven repository, so `ecom-platform` must be installed
once (`mvn -B install`) before the first build.

### Deploy

    scp deploy/shop-bff.yaml ecs-user:~
    ssh ecs-user kubectl apply -f shop-bff.yaml

## web-shop

React + Vite + TypeScript single page application. It calls the BFF with relative paths under
`/api/shop`, reads the `XSRF-TOKEN` cookie, sends `X-XSRF-TOKEN` and redirects to
`/api/shop/oauth2/authorization/keycloak` for the login.

Routes: `/`, `/products`, `/products/:productId`, `/cart`, `/checkout`, `/orders`,
`/orders/:orderId`, `/pay/:paymentId` (simulated cashier), `/account`, `/account/addresses`,
`/account/coupons`, `/account/notifications`, `/login`.

    cd web-shop
    npm install
    npm run build          # static bundle in web-shop/dist

The bundle is uploaded to the SeaweedFS bucket `frontend` under the prefix `shop/`
(`shop/index.html`, `shop/assets/...`); nginx serves it from the root of `shop.xinxi.space`.
