# API Behavior, Limits and Extension Exercises

> **Optional practice.** The course has [three labs](../BOOK-HOME.md#lab-assignments); these exercises are extra material for more depth.

**Goal:** distinguish the implemented baseline from work that would require a new contract and implementation.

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

## Reasonable extension exercises

Choose one exercise at a time:

1. **Filtering and pagination:** define allowed filters, stable ordering, page size and behavior for an unknown portfolio; then update the port (`TransactionPort`), both adapters in `portfolio.adapter.out.persistence` and the tests.
2. **Explicit quote freshness:** decide which timestamp represents the source quote and how stale data is rejected or displayed.
3. **Validation contract:** define missing, null and blank fields, precedence when several inputs are invalid, and the intended HTTP representation.
4. **History evidence:** specify whether per-lot sale allocations must survive depletion before designing storage.
5. **Alternative business rules:** define fees or lot selection in a separate extension contract.

{% hint style="warning" %}

**Discussed is not built.** Watchlists, fee accounting, tax reports and benchmark comparisons are not baseline endpoints. Advanced design documents may discuss them; their presence in documentation or feature files is not implementation evidence.

{% endhint %}

If you build one as a new feature, give it its own package, for example `watchlist/` with `domain`, `application.port.in`, `application.port.out`, `application.service`, `adapter.in.web` and `adapter.out.persistence`. Add the new feature on purpose to rule 12's list in `ArchitectureRules` and to `ArchitectureCoverageTest`. Rules 9 and 10 already check new features. See [the architecture map](../architecture/ARCHITECTURE-MAP.md).

## Turn former ambiguities into a review exercise

For a sale, compare the actual behavior with a proposed alternative:

- Invalid ticker syntax currently fails at the controller boundary. What test would distinguish that from checking portfolio existence first?
- A complete sale currently leaves an empty holding. What API, reporting and persistence changes would be needed to remove it instead?

Write a short decision and examples for the alternative. Keep them labeled as proposed behavior. The current behavior is available in the [sale reference](US-07-SELL-STOCKS.md); the exercise is to reason about a deliberate change, not to guess which implementation exists.

[Back to the API reference](../stock-portfolio-api-specification.md)
