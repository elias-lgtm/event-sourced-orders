# Event-Sourced Order Fulfillment Engine

[![Tests](https://github.com/elias-lgtm/event-sourced-orders/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/elias-lgtm/event-sourced-orders/actions/workflows/tests.yml)

A Java 21 and Spring Boot REST API that models order lifecycle changes as an append-only event stream. The current order state is reconstructed by replaying the stored events.

## Architecture

- Spring Boot REST API
- Service layer validates order state transitions
- JPA event store persists versioned order events
- H2 file database for local development
- Current order state is calculated by replaying the ordered event stream

## Features

- Create an order with a positive amount
- Capture payment for a pending order
- Ship a paid order
- Cancel an unpaid order
- Retrieve the current order projection
- Inspect the complete event history
- Enforce a unique order/version pair for stored events
- Return HTTP 409 for invalid lifecycle transitions

## Requirements

- JDK 21
- Apache Maven 3.9+

## Run locally

Start the application:

```bash
mvn spring-boot:run
```

API base URL: `http://localhost:8080/api/orders`

## Run tests

Execute the integration test suite:

```bash
mvn test
```

The tests use an isolated in-memory H2 database. They cover order creation, amount validation, payment and shipping transitions, cancellation, event history, invalid transitions, and unknown orders. GitHub Actions runs the test suite on pushes and pull requests to `main`.

## Example

Create an order:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Content-Type: application/json" \
  -d '{"amount":125.50}'
```

Use the returned `orderId` with the `/capture-payment` endpoint, then `/ship`. A transition that violates the order lifecycle returns HTTP 409.

## Scope and limitations

This is a focused event-sourcing portfolio project, not a production order platform. It uses a local H2 database and a straightforward event-append strategy. Production concurrency would require aggregate-level optimistic locking or serialized command handling. Authentication, inventory reservation, payment-provider integration, outbox delivery, snapshots, and distributed messaging are not included.

## Author

Elias Abdu — [GitHub](https://github.com/elias-lgtm)
