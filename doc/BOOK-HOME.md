# Welcome to HexaStock

Learn Domain-Driven Design (DDD) and Hexagonal Architecture with one small Java application: a personal stock portfolio. Create a portfolio, add cash, buy shares and sell them.

![Two features, portfolio and marketdata, each a hexagon between clients, databases and quote APIs](../.gitbook/assets/hexastock-at-a-glance.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/architecture/diagrams/Rendered/hexastock-at-a-glance.svg)

## Choose your starting point

<table data-view="cards">
<thead>
<tr>
<th></th>
<th></th>
<th data-hidden data-card-target data-type="content-ref"></th>
<th data-hidden data-card-cover data-type="files"></th>
</tr>
</thead>
<tbody>
<tr>
<td><strong>Start here</strong></td>
<td>Alice's sale, the key words and the fast tests.</td>
<td><a href="learning/START-HERE.md">START-HERE.md</a></td>
<td><a href="../.gitbook/assets/home-card-start-here.png">home-card-start-here.png</a></td>
</tr>
<tr>
<td><strong>From IAL to DSI</strong></td>
<td>Map the layers you know to ports and adapters.</td>
<td><a href="architecture/LAI-TO-DSI.md">LAI-TO-DSI.md</a></td>
<td><a href="../.gitbook/assets/home-card-lai-to-dsi.png">home-card-lai-to-dsi.png</a></td>
</tr>
<tr>
<td><strong>Sell Stock deep dive</strong></td>
<td>One sale in nine short stages.</td>
<td><a href="tutorial/sellStocks/SELL-STOCK-TUTORIAL.md">SELL-STOCK-TUTORIAL.md</a></td>
<td><a href="../.gitbook/assets/home-card-sell-path.png">home-card-sell-path.png</a></td>
</tr>
<tr>
<td><strong>Architecture map</strong></td>
<td>Features, ports and the rules the build checks.</td>
<td><a href="architecture/ARCHITECTURE-MAP.md">ARCHITECTURE-MAP.md</a></td>
<td><a href="../.gitbook/assets/home-card-architecture.png">home-card-architecture.png</a></td>
</tr>
<tr>
<td><strong>Lab assignments</strong></td>
<td>Practice after the stages; more labs below.</td>
<td><a href="tutorial/sellStocks/SELL-STOCK-EXERCISES.md">SELL-STOCK-EXERCISES.md</a></td>
<td><a href="../.gitbook/assets/home-card-labs.png">home-card-labs.png</a></td>
</tr>
<tr>
<td><strong>API specification</strong></td>
<td>Every endpoint, with examples and errors.</td>
<td><a href="stock-portfolio-api-specification.md">stock-portfolio-api-specification.md</a></td>
<td><a href="../.gitbook/assets/home-card-api.png">home-card-api.png</a></td>
</tr>
</tbody>
</table>

## How to use this book

![Seven core steps in order. Lab 2, lot selection, after step 4; Lab 1, a new price provider, after step 5; Lab 3, watchlists, after step 6; optional practice beside them](../.gitbook/assets/book-route.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/book-route.svg)

The course runs the labs in number order. Each lab sits after the step that teaches what it needs.

Step 7: [aggregates](DDD%20Portfolio%20and%20Transactions.md) and [concurrency](tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md).

{% hint style="info" %}

**Know what you are reading.** A page describes the current code, an exercise or proposal, or a review of alternatives. [Start Here](learning/START-HERE.md#understand-the-scope-of-each-reading) shows how to tell them apart. On a small screen, open a diagram's full-size link.

{% endhint %}

## Lab assignments

The course has three labs:

1. [A new price provider](tutorial/sellStocks/SELL-STOCK-EXERCISES.md#exercise-7-add-a-third-stock-price-provider-adapter-prove-the-hexagon-works): Exercise 7 of the sell-stock exercises, a new adapter behind an existing port.
2. [Lot selection policies](tutorial/DDD-Hexagonal-exercise.md): LIFO, HIFO and specific lots.
3. [Watchlists and Market Sentinel](tutorial/watchlists/WATCHLISTS-MARKET-SENTINEL.md): the main software architecture lab, with a required core and optional parts.

Optional practice, for more depth: the other [sell-stock exercises](tutorial/sellStocks/SELL-STOCK-EXERCISES.md), the [sell stocks kata](../sell-stocks-domain-kata/README.md) and the [API extension exercises](api/BEHAVIOUR-AND-EXTENSIONS.md).

Read the book next to the [source code](https://github.com/alfredorueda/HexaStock); the [README](https://github.com/alfredorueda/HexaStock/blob/main/README.md) explains the setup. Decisions: [architecture decision records](architecture/adr/README.md). Teachers: [teaching program](architecture/ARCHITECTURE-TRANSFORMATION-PROGRAM.md).

***

## License

This project uses a dual-license model.

* **Source code** is licensed under [Apache License 2.0](legal/LICENSE.md).
* **Book and editorial written content** are licensed under [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/).

[![License: CC BY-NC 4.0](https://licensebuttons.net/l/by-nc/4.0/88x31.png)](https://creativecommons.org/licenses/by-nc/4.0/)

You are welcome to read, share, and adapt this material for non-commercial purposes, provided that appropriate credit is given. For commercial use, including commercial training, paid courses, corporate programs, commercial publishing, or reuse within paid products or services, prior permission is required.

See the [Licensing](legal/LICENSE.md) page for full details.
