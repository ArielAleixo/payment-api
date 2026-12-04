# Payment API

RESTful payment processing API built with Java 21 and Spring Boot, integrating with PostgreSQL and the Juntos Se Faz payment gateway.

## Overview

The application provides payment creation and retrieval capabilities, with persistent idempotency handling to prevent duplicate payment requests.

The payment flow reserves a payment record in the database before communicating with the external gateway. This helps protect against duplicate requests and concurrent submissions.

## Technologies

- Java 21
- Spring Boot 4.2
- Spring Web MVC
- Spring Data JPA / Hibernate
- PostgreSQL 17
- Flyway
- Gradle
- Docker Compose
- JUnit 5 and Mockito
- Juntos Se Faz Payment Gateway

## Architecture

The application follows a layered architecture:

- **Controller:** exposes REST endpoints and handles HTTP requests.
- **Service:** implements payment creation, idempotency and update workflows.
- **Repository:** handles database persistence through Spring Data JPA.
- **Entity:** represents the payment domain in the database.
- **Gateway:** isolates communication with the external payment provider.
- **DTO:** defines request and response contracts.
- **Exception handling:** centralizes API error responses.

## Requirements

- Java 21
- Docker Desktop with Docker Compose
- Juntos Se Faz staging API token

## Configuration

Create a local environment file from the example:

```powershell
Copy-Item .env.example .env
```

Configure the variables in `.env`:

```dotenv
DB_PASSWORD=your_local_database_password
JUNTOS_SE_FAZ_API_TOKEN=your_staging_api_token
```

Do not commit `.env` or expose API credentials.

The Docker Compose configuration uses `DB_PASSWORD` to initialize PostgreSQL.

The Spring Boot application also requires the following environment variables:

- `DB_PASSWORD`
- `JUNTOS_SE_FAZ_API_TOKEN`

When running from PowerShell, configure them in the current session:

```powershell
$env:DB_PASSWORD = "your_local_database_password"
$env:JUNTOS_SE_FAZ_API_TOKEN = "your_staging_api_token"
```

When running from Eclipse, configure the same variables in the Run Configuration environment settings.

## Running the application

### 1. Start PostgreSQL

```powershell
docker compose up -d
```

The database is exposed at:

- Host: `localhost`
- Port: `5432`
- Database: `payment_db`
- Username: `payment_user`

### 2. Run database migrations and start the application

```powershell
.\gradlew.bat bootRun
```

Flyway applies pending migrations automatically when the application starts.

The API is available at:

`http://localhost:8080`

## API Endpoints

### Create a payment

`POST /api/payments`

Required header:

`Idempotency-Key: unique-request-key`

Example request:

```json
{
  "amount": 42.75,
  "currency": "BRL",
  "reference": "ORDER-123",
  "method": "PIX"
}
```

Example response:

```json
{
  "id": "generated-payment-uuid",
  "gatewayPaymentId": "gateway-payment-id",
  "amount": 42.75,
  "currency": "BRL",
  "reference": "ORDER-123",
  "method": "PIX",
  "status": "PENDING",
  "gatewayStatus": "pending",
  "environment": "staging",
  "simulated": true,
  "pixCode": "SIMULATED_PIX_CODE",
  "createdAt": "2026-12-03T12:00:00Z",
  "updatedAt": "2026-12-03T12:00:00Z"
}
```

The response above is illustrative. Actual gateway identifiers, timestamps and PIX data are returned by the provider.

### Retrieve a payment

`GET /api/payments/{id}`

Example:

```text
GET /api/payments/your-payment-uuid
```

Returns the locally persisted payment information.

## Idempotency

Payment creation requires the `Idempotency-Key` request header.

The implementation:

1. Validates the idempotency key.
2. Checks whether a payment already exists for that key.
3. Compares the original request data with the new request.
4. Returns the existing payment when the requests match.
5. Returns HTTP `409 Conflict` when the same key is reused with different request data.
6. Uses a database unique constraint to protect against concurrent reservations.

This ensures that repeated requests with the same key do not initiate another gateway request when a matching payment has already been reserved.

## Payment statuses

The application supports the following internal statuses:

- `PROCESSING`
- `PENDING`
- `APPROVED`
- `DECLINED`
- `FAILED`
- `CANCELLED`

Gateway statuses are mapped to their corresponding internal payment statuses.

## Validation and error handling

The API validates:

- Amount greater than zero.
- Maximum four decimal places.
- Three uppercase letters for currency.
- Non-empty reference and payment method.
- Maximum field lengths.
- Required idempotency key.

HTTP error responses:

| Status | Description |
|---|---|
| 400 | Invalid request, validation error or missing header |
| 404 | Payment not found |
| 409 | Idempotency key conflict |
| 502 | Payment gateway communication failure |

## Database and migrations

Flyway manages database schema changes through versioned SQL migrations.

Hibernate uses schema validation rather than automatically modifying the database schema.

Migration files are located at:

`src/main/resources/db/migration`

## Tests

Run the complete test suite:

```powershell
.\gradlew.bat clean build
```

The test suite includes coverage for:

- Application context initialization.
- Idempotency key validation.
- Payment controller endpoints.
- Payment creation and idempotency behavior.
- Concurrent payment reservation handling.
- Gateway response mapping and payment updates.

## Gateway environment

The integration currently targets the Juntos Se Faz staging environment.

Gateway responses may be simulated. PIX codes returned by staging are not real payment instructions and must not be used for actual transactions.

A gateway communication failure can leave a payment in `PROCESSING`, because the external provider may have processed the request even if the application did not receive its response. Automatic reconciliation is not currently implemented.

## Current scope

The current implementation supports payment creation and retrieval.

Gateway approval, cancellation, asynchronous processing and automatic reconciliation are not implemented in this version.

## License

This project was developed as a technical challenge.

## AI Assistance Disclosure

AI tools were used as supporting resources during the development of this project, particularly for:

- **Environment setup:** assistance with configuring the development environment, dependencies, Docker and database infrastructure.
- **Test creation:** assistance in designing and implementing automated tests for the application.
- **Error analysis and troubleshooting:** assistance in understanding build errors, debugging issues, and identifying possible solutions.

AI-generated suggestions and test implementations were used as development aids. The application was built, executed, and tested locally to validate its functionality.

The use of AI is disclosed to provide transparency about the development process.
