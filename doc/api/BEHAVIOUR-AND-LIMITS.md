# API Behavior and Limits

**Purpose:** know how the baseline API represents data and where it stops.

## Representation conventions

Creation returns `cashBalance` and `currency`; portfolio lookup returns `balance` and `createdAt`. Financial transactions are flat DTOs. A purchase has `profit: 0.00`, not null; cash transactions have quantity zero, null ticker and null unit price.

Amounts use decimal arithmetic in the domain and serialize as JSON numbers. Clients should use appropriate decimal representations when exact accounting values matter. `Money` rounds to scale two with `HALF_UP`; this is not the same rounding mode as `HALF_EVEN`.

Portfolio and financial-transaction timestamps use `LocalDateTime` without a timezone. Quote timestamps use `Instant`. Creation and quote responses hardcode `USD`; there is no multi-currency domain or conversion service.

## Current limitations

| Area | Behavior on `main` |
|---|---|
| Transaction filtering | `type` is accepted but ignored. |
| Pagination | List and history endpoints return full collections. |
| Report price failures | Provider errors propagate; no service-level zero-price fallback. |
| Holding lifecycle | Fully depleted lots are removed; an empty holding remains. |
| Historical allocations | Sale records do not preserve each consumed lot ID and allocation. |
| HTTP replay | No idempotency-key mechanism prevents duplicate submitted operations. |
| Quote freshness | External adapters can return cached quotes. |
| Input errors | The three exception handlers cover the [listed application exceptions](ERRORS.md), not every malformed request. |

One area is already guarded by the build. Business changes to holdings and lots go through `Portfolio`, because the methods that make them are package-private. The public reconstruction hooks serve the persistence mappers, and ArchUnit rule 13 fails the build if other production code calls them. Study [the aggregate boundary](../architecture/aggregates/01-CONSISTENCY-BOUNDARY.md) before extending it.

To change one of these limits, try the optional [API extensions](../extra-exercises/coding/API-EXTENSIONS.md) exercises.

[Back to the API reference](../stock-portfolio-api-specification.md)
