# invoice-api-spring-boot

Production-style invoicing REST API built with Spring Boot 4, Java 25 and PostgreSQL.

> 🚧 **In progress.** This project is being built in phases, and the features below are planned, not all finished yet.

## Planned features

- **Customers and products:** CRUD with validation, pagination, sorting and search by name
- **Invoices:** draft invoices with line items, totals always calculated on the server, and invoice numbers like `INV-2026-0001`
- **Invoice lifecycle:** DRAFT → SENT → PAID / OVERDUE / CANCELLED, enforced in one place, with clear `409 Conflict` errors and optimistic locking
- **Payments:** partial payments, with the invoice marked PAID automatically once it's fully paid
- **Overdue handling:** a daily scheduled job that marks unpaid invoices past their due date as overdue
- **PDF invoices:** `GET /invoices/{id}/pdf`
- **Reports:** totals invoiced, paid, outstanding and overdue for a date range
- **Security:** stateless JWT authentication (access and refresh tokens) with ADMIN and ACCOUNTANT roles
- **API docs and errors:** OpenAPI / Swagger UI, and RFC 9457 `ProblemDetail` error responses
- **Operations:** Actuator health and metrics, structured JSON logging, and a request correlation ID
- **Quality:** unit, slice and Testcontainers integration tests, with at least 80% coverage enforced by JaCoCo
- **Delivery:** Docker image, `docker compose up` for local runs, and GitHub Actions CI publishing to GHCR

## Tech stack

Java 25 · Spring Boot 4.1 · Spring Data JPA · Spring Security · PostgreSQL 17 · Flyway · MapStruct ·
springdoc-openapi · OpenPDF · JUnit 5 · Testcontainers · Maven · Docker · GitHub Actions

## License

[MIT](LICENSE)
