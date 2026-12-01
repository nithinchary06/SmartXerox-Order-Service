# SmartXerox Order Service

Order lifecycle microservice coordinating Shop, Document, and Pricing services. It validates dependencies, calculates quotes server-side, stores a pricing snapshot, and provides secure order tracking.

## Stack
Java 17 · Spring Boot 3.4.5 · Maven · MySQL · H2 tests · REST clients

## Run
Create smartxerox_order_db, set environment variables from .env.example, then run:

    mvn spring-boot:run

## API
See docs/API.md.

## Tests

    mvn clean verify
