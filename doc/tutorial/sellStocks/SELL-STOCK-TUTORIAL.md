---
description: Follow one stock sale from its specification to a tested HTTP response.
icon: route
---

# Sell Stock Deep Dive

How does Alice’s order to sell 12 shares become a cash payment and a record in her portfolio? Start with [the numbers on paper](SELL-STOCK-01-BEHAVIOUR.md). Then check them in Java and follow the code that updates her shares.

The diagram maps all nine stages. For your first session, follow just the first three stops in [the domain](SELL-STOCK-DOMAIN-TUTORIAL.md). The web application and database come later.

![The nine stages placed on the hexagon, with tests around it all](../../../.gitbook/assets/sell-journey-map.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-journey-map.svg)

## How to use this tutorial

Work through **one stage per sitting**: each page has one goal, a small task and a checkpoint. Each comprehension exercise fits right after its stage. Leave the coding exercises and the references until you finish the core path.

You should know Java classes, interfaces, collections and basic JUnit. Spring helps from Stage 4 onwards. Stages 1–3 need only JDK 25 and the Maven wrapper: no database, Docker or market API key.

## Learning path

Each stage takes 10–20 minutes.

| Stage | What you will be able to do |
| --- | --- |
| [1. Specify the sale](SELL-STOCK-01-BEHAVIOUR.md) | Calculate the result before reading implementation code. |
| [2. Model and test the aggregate](SELL-STOCK-02-DOMAIN-TEST.md) | Express the sale as an observable domain behavior. |
| [3. Follow the FIFO algorithm](SELL-STOCK-03-FIFO.md) | Trace every lot mutation and explain the invariants. |
| [4. Cross the HTTP boundary](SELL-STOCK-04-HTTP-AND-PORTS.md) | Map a request onto the ports and feature packages. |
| [5. Coordinate the use case](SELL-STOCK-05-ORCHESTRATION.md) | Separate application orchestration from domain decisions. |
| [6. Save and reload the aggregate](SELL-STOCK-06-PERSISTENCE.md) | Explain mapping, identity, FIFO order and query costs. |
| [7. Protect consistency](SELL-STOCK-07-CONSISTENCY.md) | Distinguish business invariants, transactions and concurrency. |
| [8. Trace failures](SELL-STOCK-08-ERRORS.md) | Locate each failure and explain its HTTP response. |
| [9. Verify the complete flow](SELL-STOCK-09-VERIFICATION.md) | Connect deterministic HTTP tests to the specification. |

## The example we keep throughout

The stages follow Alice's sale from [Start Here](../../learning/START-HERE.md). She holds two AAPL lots: **10 shares bought at 100.00**, then **5 shares bought at 120.00**. She sells 12 shares at **150.00**. [Stage 1](SELL-STOCK-01-BEHAVIOUR.md) works out the result.

The baseline assumes USD, whole shares and no fees and no taxes.

Stage 4 places the sale on the [ports and feature packages](SELL-STOCK-04-HTTP-AND-PORTS.md#map-the-packages-to-responsibilities).

## Course labs

The [three labs](../../labs/LABS.md) build on this tutorial. [Lab 1 · A new price provider](../../labs/lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md) needs Stages 4–9. [Lab 2 · Lot selection policies](../../labs/lab-2-lot-selection/LAB-2-LOT-SELECTION.md) starts from Stages 1–3, and its section 3 also needs Stages 4–9. [Lab 3 · Watchlists and Market Sentinel](../../labs/lab-3-watchlists/LAB-3-WATCHLISTS.md) needs the whole tutorial.

## Optional practice and reference

* [Comprehension exercises](../../extra-exercises/comprehension/SELL-STOCK-COMPREHENSION.md) — short written answers; try each one after its stage.
* [Coding exercises](../../extra-exercises/EXTRA-EXERCISES.md#optional-coding-exercises) — optional: two extend the baseline, and the sell stocks kata is a project of its own.
* [References and further reading](SELL-STOCK-REFERENCE.md) — bibliography, companion chapters, source map and toolchain.
* [Project overview](HEXASTOCK-PROJECT-OVERVIEW.md) — the broader system.
* [Domain-only companion](SELL-STOCK-DOMAIN-TUTORIAL.md) — Stages 1–3 as three short sessions, with extra practice.

**Start here:** [Stage 1: specify the sale](SELL-STOCK-01-BEHAVIOUR.md).
