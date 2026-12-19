# Commerce Platform API

A Java 17 and Spring Boot 2.7.18 backend for browsing products, managing carts and wishlists, and placing orders. The most interesting case is checkout when two customers try to buy the last unit of a product.

## Run the integration tests

Use JDK 17 or 21. The Gradle 8.7 wrapper downloads dependencies on the first run, including the Stanford CoreNLP models.

- Windows PowerShell: `.\gradlew.bat clean test`
- Linux or macOS: `./gradlew clean test`

Open `build/reports/tests/test/index.html` for the report. The tests use H2 in PostgreSQL compatibility mode and Flyway migrations. No live payment credentials, external database or catalog dump are needed.

## Code tour

| Question | Where to look |
| --- | --- |
| Can two buyers purchase the last unit? | [Concurrent checkout and payment tests](src/test/java/com/commerce/order/CheckoutOrderAndPaymentIntegrationTest.java) |
| How are payment signatures and callbacks handled? | [Payment service](src/main/java/com/commerce/service/PaymentService.java) |
| What happens to a guest cart at login? | [Cart merge tests](src/test/java/com/commerce/cart/CartAndMergeIntegrationTest.java) |
| How are wishlists isolated by account? | [Account tests](src/test/java/com/commerce/account/ProfileAddressWishlistIntegrationTest.java) and [wishlist service](src/main/java/com/commerce/service/WishlistService.java) |

The REST controllers delegate to transactional services backed by Spring Data JPA. Wishlist additions check product existence without fetching the full product entity. Product cards are loaded in batches.

## Scope

This repository contains the backend only. For local development use a disposable PostgreSQL database with the main_schema and catalog_schema schemas. Configure SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD and a private JWT_SECRET of at least 64 random bytes. Set CATALOG_IMPORT_ON_STARTUP=false without a seed file. See [application configuration](src/main/resources/application.yml) for Redis, Solr and webhook settings. The default HTTP port is 8082.

The test suite covers simulated payment flows. It does not certify live payment processing, deployed infrastructure or PostgreSQL concurrency behaviour.
