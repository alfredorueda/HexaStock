# API Behavior and Limits

**Purpose:** know how the baseline API represents data and where it stops.

## Representation conventions

Creation returns `cashBalance` and `currency`; portfolio lookup returns `balance` and `createdAt`. Financial transactions are flat DTOs. A purchase has `profit: 0.00`, not null; cash transactions have quantity zero, null ticker and null unit price.

Amounts use decimal arithmetic in the domain and serialize as JSON numbers. Clients should use appropriate decimal representations when exact accounting values matter. `Money` rounds to scale two with `HALF_UP`; this is not the same rounding mode as `HALF_EVEN`.

Portfolio and financial-transaction timestamps use `LocalDateTime` without a timezone. Quote timestamps and the expiry times of [US-13](US-13-REGISTER-AND-SIGN-IN.md) use `Instant`. Closing prices and the value history use dates without a time. Creation and quote responses hardcode `USD`; there is no multi-currency domain or conversion service.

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
| Price of zero | Some providers send a price of 0 for a symbol they do not know. The answer is then 400, title `Invalid Amount`, and not 503. |
| Past prices | Only the `demomarket` provider has them. With the others, [US-12](US-12-GET-CLOSING-PRICES.md) returns 501, and so does [US-11](US-11-GET-VALUE-HISTORY.md) once shares were bought on an earlier day. |
| Accounts | E-mail addresses are not confirmed, passwords cannot be recovered and sign-in attempts are not limited. |
| Input errors | The four exception handlers cover the [listed application exceptions](ERRORS.md), not every malformed request. A missing or null amount returns 400. A blank portfolio ID or an amount too large for the database still ends in 500. |
| Write conflicts | With MongoDB, a request that meets a write conflict three times ends in 500. The data stays correct, and the client can send it again. |
| Portfolio IDs | MySQL ignores the difference between capital and small letters, so an ID sent in capitals finds the portfolio, and the new transaction keeps the ID as it was sent. With MongoDB the same request returns 404. |

One area is already guarded by the build. Business changes to holdings and lots go through `Portfolio`, because the methods that make them are package-private. The public reconstruction hooks serve the persistence mappers, and ArchUnit rule 13 fails the build if other production code calls them. Study [the aggregate boundary](../architecture/aggregates/01-CONSISTENCY-BOUNDARY.md) before extending it.

To change one of these limits, try the optional [API extensions](../extra-exercises/coding/API-EXTENSIONS.md) exercises.

[Back to the API reference](../stock-portfolio-api-specification.md)
