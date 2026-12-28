# Holdings performance: from calculation to scaling decisions

A report combines purchase history, remaining lots and a market quote. Before optimizing it, establish what each number means and what work the request performs.

Only **Approach A**, in-memory calculation, is implemented on `main`. The other approaches below are design studies. They do not imply existing query ports, snapshot tables or event infrastructure.

![Four approaches compared: approach A on main moves T rows into Java; B, C and the projection move K rows](../../../.gitbook/assets/read-reporting-approaches.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/portfolioReporting/diagrams/Rendered/reporting-approaches.svg)

## Learning route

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
<td><strong>1. Calculate one report</strong></td>
<td>Explain the current metrics and trace their sources.</td>
<td>Needs: portfolio, holding, lot and FIFO.</td>
<td><a href="01-CURRENT-CALCULATION.md">01-CURRENT-CALCULATION.md</a></td>
</tr>
<tr>
<td><strong>2. Measure before optimizing</strong></td>
<td>Separate CPU work, retained memory, allocations and I/O.</td>
<td>Needs: lesson 1.</td>
<td><a href="02-MEASUREMENT.md">02-MEASUREMENT.md</a></td>
</tr>
<tr>
<td><strong>3. Query and aggregate differently</strong></td>
<td>Compare database and hybrid aggregation.</td>
<td>Needs: basic SQL and output ports.</td>
<td><a href="03-QUERY-ALTERNATIVES.md">03-QUERY-ALTERNATIVES.md</a></td>
</tr>
<tr>
<td><strong>4. Maintain a projection</strong></td>
<td>Reason about consistency and recovery.</td>
<td>Needs: transactions. Optional advanced lesson.</td>
<td><a href="04-SNAPSHOTS.md">04-SNAPSHOTS.md</a></td>
</tr>
</tbody>
</table>

For a first session, complete only [lesson 1](01-CURRENT-CALCULATION.md) and its numerical checkpoint. Return to the remaining lessons when discussing performance requirements.

## Keep reads and writes distinct

A reporting query can inspect many transactions without making them children of the portfolio aggregate. Write boundaries follow invariants; read models follow query needs. See [history and scale](../../architecture/aggregates/02-HISTORY-AND-SCALE.md).

The public response is documented in [US-09](../../api/US-09-GET-HOLDINGS-PERFORMANCE.md). Domain calculations return `HoldingPerformance`; the REST adapter maps that to `HoldingDTO`.

## Source and further reading

- [Calculator](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/domain/reporting/HoldingPerformanceCalculator.java) and [calculator tests](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/domain/reporting/HoldingPerformanceCalculatorTest.java).
- [Reporting service](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/service/ReportingService.java) and [service tests](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/application/service/ReportingServiceTest.java).
- Martin Fowler, [CQRS](https://martinfowler.com/bliki/CQRS.html), for the separation of read and write models and its added complexity.
- Chris Richardson, [Transactional outbox](https://microservices.io/patterns/data/transactional-outbox.html), for durable event publication and duplicate delivery concerns.
- Oracle, [Java 25 BigDecimal](https://docs.oracle.com/en/java/javase/25/docs/api/java.base/java/math/BigDecimal.html), for decimal arithmetic and explicit rounding.
- Vaughn Vernon, *Implementing Domain-Driven Design*, 2013, for aggregate and architectural trade-offs.
