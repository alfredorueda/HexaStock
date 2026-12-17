# Sell Stock Deep Dive

Follow one stock sale from its specification to a tested HTTP response. It uses HexaStock's code to teach Domain-Driven Design, Hexagonal Architecture and requirements traceability.

## How to use this tutorial

Work through **one stage per sitting**. Each page has one goal, a small task and a checkpoint. Stop at the checkpoint; the optional references and exercises can wait until you finish the core path.

You should know Java classes, interfaces, collections and basic JUnit. Spring helps from Stage 4 onwards. Stages 1–3 need only JDK 25 and the Maven wrapper: no database, Docker or market API key.

Code listings are excerpts; follow the links for the full source.

## Learning path

Times include reading and a short look at the code.

| Stage | What you will be able to do | Study time |
| --- | --- | --- |
| [1. Specify the sale](SELL-STOCK-01-BEHAVIOUR.md) | Calculate the result before reading implementation code. | 10–15 min |
| [2. Model and test the aggregate](SELL-STOCK-02-DOMAIN-TEST.md) | Express the sale as an observable domain behaviour. | 15–20 min |
| [3. Follow the FIFO algorithm](SELL-STOCK-03-FIFO.md) | Trace every lot mutation and explain the invariants. | 15–20 min |
| [4. Cross the HTTP boundary](SELL-STOCK-04-HTTP-AND-PORTS.md) | Map a request onto the ports and feature packages. | 10–15 min |
| [5. Coordinate the use case](SELL-STOCK-05-ORCHESTRATION.md) | Separate application orchestration from domain decisions. | 10–15 min |
| [6. Save and reload the aggregate](SELL-STOCK-06-PERSISTENCE.md) | Explain mapping, identity, FIFO order and query costs. | 15–20 min |
| [7. Protect consistency](SELL-STOCK-07-CONSISTENCY.md) | Distinguish business invariants, transactions and concurrency. | 15–20 min |
| [8. Trace failures](SELL-STOCK-08-ERRORS.md) | Locate each failure and explain its HTTP response. | 10–15 min |
| [9. Verify the complete flow](SELL-STOCK-09-VERIFICATION.md) | Connect deterministic HTTP tests to the specification. | 15–20 min |

## The example we keep throughout

The stages follow Alice's sale from [Start Here](../../learning/START-HERE.md). She holds two AAPL lots: **10 shares bought at 100.00**, then **5 shares bought at 120.00**. She sells 12 shares at **150.00**. [Stage 1](SELL-STOCK-01-BEHAVIOUR.md) works out the result.

The baseline assumes USD, whole shares and no fees, taxes or settlement.

Stage 4 places the sale on the [original hexagonal diagram](SELL-STOCK-04-HTTP-AND-PORTS.md#the-original-hexagonal-view).

## Optional practice and reference

* [Exercises](SELL-STOCK-EXERCISES.md) — pick one after the matching stage; the coding tasks extend the baseline.
* [References and further reading](SELL-STOCK-REFERENCE.md) — bibliography, companion chapters, source map and toolchain.
* [Project overview](HEXASTOCK-PROJECT-OVERVIEW.md) — the broader system.
* [Domain-only companion](SELL-STOCK-DOMAIN-TUTORIAL.md) — a longer treatment of the domain.
