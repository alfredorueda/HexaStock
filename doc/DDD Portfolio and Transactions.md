# Portfolio and Transaction Aggregates

Why does a portfolio contain holdings and lots, but keep transaction history separately? This learning path answers that question in three short parts.

**Prerequisites:** the [domain vocabulary](tutorial/sellStocks/UBIQUITOUS-LANGUAGE.md) and the [domain-only sale tutorial](tutorial/sellStocks/SELL-STOCK-DOMAIN-TUTORIAL.md).

<table data-view="cards">
<thead>
<tr>
<th></th>
<th></th>
<th></th>
<th data-hidden data-card-target data-type="content-ref"></th>
</tr>
</thead>
<tbody>
<tr>
<td><strong>1. Choose a consistency boundary</strong></td>
<td>Which state must change together?</td>
<td>Explain the current aggregate and service responsibilities.</td>
<td><a href="architecture/aggregates/01-CONSISTENCY-BOUNDARY.md">01-CONSISTENCY-BOUNDARY.md</a></td>
</tr>
<tr>
<td><strong>2. Query history separately</strong></td>
<td>Why separate current state from history?</td>
<td>Identify current limitations and design a pagination extension.</td>
<td><a href="architecture/aggregates/02-HISTORY-AND-SCALE.md">02-HISTORY-AND-SCALE.md</a></td>
</tr>
<tr>
<td><strong>3. Compare alternatives</strong></td>
<td>When would another design be justified?</td>
<td>Compare four options without treating one as universally correct.</td>
<td><a href="architecture/aggregates/03-ALTERNATIVES.md">03-ALTERNATIVES.md</a></td>
</tr>
</tbody>
</table>

Each part takes about 8–10 minutes. Complete the checkpoint before continuing.

## Current implementation at a glance

![Portfolio, Holding and Lot inside the aggregate; transaction records outside it, keeping only a PortfolioId; the service saves both in one database transaction](../.gitbook/assets/arch-aggregate-boundary.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/arch-aggregate-boundary.svg)

`Portfolio` owns cash and a map of `Holding` objects keyed by `Ticker`. Each holding contains purchase lots. Financial transactions are separate immutable domain records associated by `PortfolioId`; they are not a collection inside `Portfolio`.

The application service coordinates the portfolio update and transaction recording within a database transaction. The outbound interface is `TransactionPort`, declared in `portfolio/application/port/out`, not a domain-layer `TransactionRepository`.

This design separates responsibilities. It does **not** make active holdings bounded, implement pagination, provide a tamper-proof ledger or prove production scalability. The following chapters distinguish those potential improvements from the code on `main`.

## Further reading

- Evans, Eric. *Domain-Driven Design*. Addison-Wesley, 2003. Aggregate boundaries and invariants.
- Vernon, Vaughn. *Implementing Domain-Driven Design*. Addison-Wesley, 2013. Aggregate design and application services.
- Nilsson, Jimmy. *Applying Domain-Driven Design and Patterns*. Addison-Wesley, 2006. Modeling and implementation trade-offs.
- Fowler, Martin. *Patterns of Enterprise Application Architecture*. Addison-Wesley, 2002. Domain models and transaction boundaries.
- Fowler, Martin. [CQRS](https://martinfowler.com/bliki/CQRS.html), 2011. Separate read and update models and their costs.
- Young, Greg. [CQRS Documents](https://cqrs.files.wordpress.com/2010/11/cqrs_documents.pdf), 2010. Additional background for the advanced alternative.
