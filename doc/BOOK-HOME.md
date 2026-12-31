# Welcome to HexaStock

Alice buys a share for 100.00 and sells it for 150.00. How much money comes in? How much has she earned? [Start with Alice’s sale](learning/START-HERE.md) and check your answer in Java.

HexaStock is a personal stock portfolio application for the Information Systems Design course (ISD in English, DSI in Catalan and Spanish). You will learn Domain-Driven Design (DDD) and Hexagonal Architecture by following a sale from the business rules to the running application.

Run the Java tests from the command line with the included Maven wrapper or in any Java IDE that supports Maven. In ISD classes we use optional IntelliJ IDEA shortcuts to repeat the same commands with one click.

**[Starting a lab?](labs/LABS.md#public-checks)** Start Docker and run just **00 - Check my environment**. Once all ten checks pass, you’re ready for class.

![Three features, identity, portfolio and marketdata, each a hexagon between clients, databases and price APIs](../.gitbook/assets/hexastock-at-a-glance.png)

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
<td>Work out Alice’s sale and run your first test.</td>
<td><a href="learning/START-HERE.md">START-HERE.md</a></td>
<td><a href="../.gitbook/assets/home-card-start-here.png">home-card-start-here.png</a></td>
</tr>
<tr>
<td><strong>From IAL to ISD</strong></td>
<td>See where the responsibilities of your IAL ticketing app fit in HexaStock.</td>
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
<td><strong>Labs</strong></td>
<td>Three labs, public checks and expected results.</td>
<td><a href="labs/LABS.md">LABS.md</a></td>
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

**In the first class**, work out [Alice’s sale](learning/START-HERE.md) and [connect it to the layers you used in IAL](architecture/LAI-TO-DSI.md).

**Over the next sessions**, follow [the sale tutorial](tutorial/sellStocks/SELL-STOCK-TUTORIAL.md) in steps 4 and 5 of the diagram. Save [the exercise in step 3](learning/LESSON-GUARD-THE-BOUNDARIES.md) until you have studied [the architecture map in step 6](architecture/ARCHITECTURE-MAP.md).

![Seven core steps in order. Lab 1, a new price provider, and Lab 2, lot selection, after step 5; Lab 3, watchlists, after step 6. Two separate boxes hold the optional material: extra exercises and go deeper](../.gitbook/assets/book-route.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/learning/diagrams/Rendered/book-route.svg)

The course runs the three labs in number order. Each lab sits after the step that teaches its main idea; section 3 of Lab 2 also uses step 5, which you read for Lab 1. The extra exercises are optional: pick them up whenever you want more practice.

Step 7: [aggregates](DDD%20Portfolio%20and%20Transactions.md) and [concurrency](tutorial/CONCURRENCY-PESSIMISTIC-LOCKING.md).

{% hint style="info" %}

**Know what you are reading.** A page describes the current code, a lab, an extra exercise, a proposal or a review of alternatives. [Start Here](learning/START-HERE.md#understand-the-scope-of-each-reading) shows how to tell them apart. On a small screen, open a diagram's full-size link.

{% endhint %}

## See it in your browser

![HexaStock on a computer and on a phone](../.gitbook/assets/frontend-hero.png)

[Open the full-resolution screenshot](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/.gitbook/assets/frontend-hero.png)

HexaStock also has a front end, made with React. Create an account, buy and sell shares, and see the use cases at work: [start the front end](frontend/FRONTEND.md).

## Labs

Each lab includes public tests and explains what already works on the starting revision. Do the labs in this order.

1. [Lab 1 · A new price provider](labs/lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md): a new adapter behind an existing port.
2. [Lab 2 · Lot selection policies](labs/lab-2-lot-selection/LAB-2-LOT-SELECTION.md): LIFO and HIFO next to FIFO, with the rules in the domain.
3. [Lab 3 · Watchlists and Market Sentinel](labs/lab-3-watchlists/LAB-3-WATCHLISTS.md): the main software architecture lab of the first part of the course, for teams of 4, with a required core and optional parts.

See [The three labs](labs/LABS.md) for team sizes, estimated effort and suggested reading.

## Extra exercises (optional)

Optional practice for more depth. Start with the questions; add a coding exercise if you want one.

* [Comprehension exercises](extra-exercises/comprehension/SELL-STOCK-COMPREHENSION.md): five reasoning questions placed after the sell stages.
* Coding: [maximum sale percentage](extra-exercises/coding/MAX-SALE-PERCENTAGE.md), [API extensions](extra-exercises/coding/API-EXTENSIONS.md) and the [sell stocks kata](extra-exercises/coding/sell-stocks-kata/README.md).

[About the extra exercises](extra-exercises/EXTRA-EXERCISES.md) explains how they fit together.

## Going further (optional)

After [Stage 6](tutorial/sellStocks/SELL-STOCK-06-PERSISTENCE.md), [trace Alice’s sale through both versions](learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md). The layered and hexagonal designs apply the same trading rules. What changes when you save the portfolio?

## Keep the code at hand

Read the book next to the [source code](https://github.com/alfredorueda/HexaStock); the [README](https://github.com/alfredorueda/HexaStock/blob/main/README.md) explains the setup. Decisions: [architecture decision records](architecture/adr/README.md). Teachers: [teaching program](architecture/ARCHITECTURE-TRANSFORMATION-PROGRAM.md).

***

## License

The code and the book have different licenses.

* **Source code** is licensed under [Apache License 2.0](legal/LICENSE.md).
* **Book and editorial written content** are licensed under [CC BY-NC 4.0](https://creativecommons.org/licenses/by-nc/4.0/).

[![License: CC BY-NC 4.0](https://licensebuttons.net/l/by-nc/4.0/88x31.png)](https://creativecommons.org/licenses/by-nc/4.0/)

You may share and adapt the book for non-commercial purposes under CC BY-NC 4.0. Give appropriate credit, link to the license, indicate changes and retain notices of earlier modifications. Do not imply endorsement. The license defines non-commercial use by its primary purpose. For commercial reuse, including commercial training or publishing, seek permission unless an exception or limitation applies. Check separate credits for third-party material.

See the [Licensing](legal/LICENSE.md) page for full details.
