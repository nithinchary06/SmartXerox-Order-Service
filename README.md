# SmartXerox Order Service

Order lifecycle microservice coordinating Shop, Document, and Pricing services. It validates dependencies, calculates quotes server-side, stores a pricing snapshot, and provides secure order tracking.

## Stack
Java 17 · Spring Boot 3.4.5 · Maven · MySQL · H2 tests · REST clients

## Responsibilities
- Confirm the shop is OPEN and accepting orders
- Confirm uploaded document is CLEAN
- Request a backend pricing quote (never trust client-supplied prices)
- Persist document/settings and quote snapshot
- Create a private order tracking token
- Manage payment/order state transitions

## Run
Create smartxerox_order_db, set environment variables from .env.example, configure service URLs and service keys, then run:

    mvn spring-boot:run

## API
See docs/API.md.

## Tests

    mvn clean verify

Integration tests mock the dependent services. Cross-service end-to-end deployment testing is a later integration stage.
