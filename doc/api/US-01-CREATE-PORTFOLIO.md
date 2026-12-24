# US-01: Create Portfolio

**Purpose:** Create a portfolio with zero cash before making deposits or trades.

**Endpoint:** `POST /api/portfolios`. The default local base URL is `http://localhost:8081`.

## Request example

```json
{
  "name": "Savings"
}
```

## Acceptance criteria

The existing criterion identifiers remain stable. Read these alongside the [error contract](../stock-portfolio-api-specification.md#1-global-error-contract).

- **US-01.AC-1:** Given the name `Savings`, creating a portfolio returns **201 Created**, a generated ID and a `Location` header pointing to its URI. The body has `id`, `name`, `cashBalance: 0.00` and `currency: "USD"`.

## Response example

```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Savings",
  "cashBalance": 0.00,
  "currency": "USD"
}
```

## Details and limits

The `Location` URI is derived from the incoming request. With the default local server it begins `http://localhost:8081/api/portfolios/`.

{% hint style="warning" %}

**Two field names.** `CreatePortfolioResponseDTO` uses `cashBalance`. The lookup DTO uses `balance`; clients should not assume both responses have identical fields.

{% endhint %}

The owner is always the signed-in user, so the request has no field for it.

`Portfolio.create` removes the spaces around the name. A name that is missing, empty or longer than 60 characters returns **400**, title `Invalid Portfolio Name`.

## Trace to the code

`PortfolioRestController.createPortfolio` → `PortfolioLifecycleService.createPortfolio` → `Portfolio.create`.

[Canonical Gherkin](https://github.com/alfredorueda/HexaStock/blob/main/doc/features/create-portfolio.feature) describes the examples. It is not executed by Cucumber; `@SpecificationRef` links selected JUnit tests to requirements and does not guarantee complete coverage.

Next: [US-02: Get Portfolio](US-02-GET-PORTFOLIO.md) · [Back to the API reference](../stock-portfolio-api-specification.md)
