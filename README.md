# Cosmo Cats Marketplace

The product API stores data in PostgreSQL. Spring Data JPA maps Java entities to tables, and Liquibase applies versioned schema changes when the application starts. Lab 4 adds order events through Kafka.

## Run locally

Docker must be running. In this project directory:

    docker compose up -d
    .\mvnw.cmd spring-boot:run

The product API is available at http://localhost:8080/api/products. For example:

    Invoke-RestMethod http://localhost:8080/api/products
    Invoke-RestMethod -Method Post http://localhost:8080/api/products -ContentType 'application/json' -Body '{"name":"Cosmic milk","price":3.50}'

After creating a product, use its ID to place an order:

    Invoke-RestMethod -Method Post http://localhost:8080/api/orders -ContentType 'application/json' -Body '{"productIds":[1],"catNames":["Luna"]}'

The order endpoint returns HTTP 202 after Kafka confirms the message. The response `orderId` is the event ID; the database creates its own numeric ID later. `OrderProducer` sends an Avro `order-placed` event with the event ID, cat names, product IDs, unit prices and total. `OrderConsumer` reads the event and writes the order and items with Spring Data JPA. The `event_id` database constraint avoids saving the same event twice. The Avro serializer registers the schema in Schema Registry.

Compose starts PostgreSQL, Kafka and Schema Registry. Their local ports are 5432, 9092 and 8081. If a port is already in use, stop the other service or change the Compose port and corresponding environment variable (`DB_URL`, `KAFKA_BOOTSTRAP_SERVERS`, `SCHEMA_REGISTRY_URL`).

Stop the application with Ctrl+C. The command "docker compose down" stops the database container and keeps its data volume.

The local Compose file uses the cosmocats database and user. Set DB_URL, DB_USER, and DB_PASSWORD to connect to another PostgreSQL instance. If port 5432 is occupied, set POSTGRES_PORT for Compose and point DB_URL to that port.

## Database design

- category: category ID and unique name.
- product: product ID, name, price, and optional category ID. Names are unique within a category.
- customer_order: order ID and total.
- order_item: links an order to a product and stores quantity and unit price at purchase time.

Liquibase's master changelog includes the initial tables and a separate change for indexes and uniqueness constraints. Hibernate validates the migrated schema instead of creating tables.

The existing product endpoints remain available. ProductRequest accepts an optional categoryId. Category and order CRUD are implemented in CategoryService and OrderService through Spring Data repositories; no HTTP endpoints for those services are part of this lab's requirements.

## Verify

    .\mvnw.cmd clean verify

This runs unit and controller tests, a producer/consumer round trip through Embedded Kafka, starts PostgreSQL with Testcontainers for database tests, and creates target/site/jacoco/index.html. Maven fails if service package line coverage is below 60% or overall line coverage is below 80%. Docker must be running for the database tests.
