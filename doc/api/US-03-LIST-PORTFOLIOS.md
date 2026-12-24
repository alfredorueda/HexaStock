# US-03: List All Portfolios

**Purpose:** See the portfolios of the signed-in user, and nobody else's.

**Endpoint:** `GET /api/portfolios`. The default local base URL is `http://localhost:8081`.

## Acceptance criteria

The existing criterion identifiers remain stable. Read these alongside the [error contract](../stock-portfolio-api-specification.md#1-global-error-contract).

- **US-03.AC-1:** When the user has portfolios, return **200 OK** with an array of their lookup representations. For `Savings`, `Trading` and `Travel` with balances 1000.00, 2500.00 and 0.00, those values appear in the corresponding entries.
- **US-03.AC-2:** When the user has no portfolios, return **200 OK** with `[]`.

## Response example

```json
[
  {
    "id": "portfolio-savings",
    "name": "Savings",
    "balance": 1000.00,
    "createdAt": "2025-01-15T10:30:00"
  }
]
```

## Details and limits

The example array contains one portfolio for readability; IDs shown in examples are placeholders. The endpoint has no pagination and does not promise an order.

`Travel` can have zero cash without a zero-value deposit: creation already starts at zero. A deposit of zero is rejected.

## Trace to the code

`PortfolioRestController.getPortfolios` → `PortfolioLifecycleService.getPortfolios` → `PortfolioPort.getPortfoliosOf`.

[Canonical Gherkin](https://github.com/alfredorueda/HexaStock/blob/main/doc/features/list-portfolios.feature) describes the examples. It is not executed by Cucumber; `@SpecificationRef` links selected JUnit tests to requirements and does not guarantee complete coverage.

Next: [US-04: Deposit Funds](US-04-DEPOSIT-FUNDS.md) · [Back to the API reference](../stock-portfolio-api-specification.md)
