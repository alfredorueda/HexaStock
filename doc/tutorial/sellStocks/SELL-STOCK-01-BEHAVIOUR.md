---
description: Calculate the result before reading implementation code.
---

# 1. Specify the sale

![Stage 1 of 9](../../../.gitbook/assets/sell-path-1.png)

**Time:** 10–15 min.

## Start with observable behavior

Alice bought 10 shares at 100.00 each and another 5 at 120.00 each. She sells 8 at 150.00 each, starting with the oldest shares. How much cash comes in? How many shares remain? Write down your answers before checking the table below.

## Use one vocabulary

| Term | Meaning in this use case |
| --- | --- |
| Portfolio | An investor's cash and stock holdings |
| Holding | All shares of one ticker within a portfolio |
| Lot | A purchase batch with its price, time and remaining shares |
| FIFO | Consume the oldest available purchase lots first |
| Proceeds | Sale price multiplied by shares sold |
| Cost basis | Original purchase cost of the shares consumed |
| Profit | Proceeds minus cost basis; a negative result is a loss |

A trader, a developer and a tester should agree on what a sale consumes and what a lot means. Using and refining that shared model in conversation, specifications and code is the point of **Ubiquitous Language**. Matching names alone cannot establish that agreement.

## Work the example on paper

Each scenario starts fresh from two lots, with a sale price of **150.00**. Here is `US-07.FIFO-2`, a sale of 12 shares:

![Lot 1 (10 at 100.00) is sold out and Lot 2 (5 at 120.00) gives 2; proceeds 1800.00 = cost basis 1240.00 + profit 560.00](../../../.gitbook/assets/sell-alice-sale.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-alice-sale.svg)

| Scenario | Shares sold | Proceeds | Cost basis | Profit | Shares left |
| --- | ---: | ---: | ---: | ---: | ---: |
| `US-07.FIFO-1` | 8 | 1200.00 | 800.00 | 400.00 | 7 |
| `US-07.FIFO-2` | 12 | 1800.00 | 1240.00 | 560.00 | 3 |

```text
proceeds   = 12 × 150.00                  = 1800.00
cost basis = 10 × 100.00 + 2 × 120.00      = 1240.00
profit     = 1800.00 − 1240.00             =  560.00
```

{% hint style="warning" %}

**Cash increases by proceeds, not profit.** Cost basis describes money spent at purchase time; subtracting it from cash again would charge for the same shares twice.

{% endhint %}

## Read the scenario

The same calculation appears in [sell-stocks.feature](https://github.com/alfredorueda/HexaStock/blob/main/doc/features/sell-stocks.feature), linked to [US-07 in the API specification](../../api/US-07-SELL-STOCKS.md). The file uses Gherkin to describe the starting conditions (Given), the action (When) and the expected result (Then).

**No tool runs the feature file here.** JUnit tests check the results. The `@SpecificationRef` label tells you which scenario a test covers.

A shortened version of `US-07.FIFO-2`:

```gherkin
Scenario: Selling shares consumed across multiple lots
  When I sell 12 shares of AAPL
  Then the sale response contains:
    | Field     | Value   |
    | proceeds  | 1800.00 |
    | costBasis | 1240.00 |
    | profit    |  560.00 |
  And FIFO consumed 10 shares from Lot #1 at 100.00 and 2 shares from Lot #2 at 120.00
  And Lot #1 is fully depleted and removed
  And the portfolio cash balance has increased by 1800.00
```

The acceptance criteria also cover failures. [Stage 8](SELL-STOCK-08-ERRORS.md) maps them to HTTP responses.

## Checkpoint

From a fresh starting state, sell 11 shares at 150.00. Calculate proceeds, cost basis, profit and the remaining lots. Explain which amount increases cash.

<details>

<summary>Check your answer</summary>

Proceeds are **1650.00**, cost basis **1120.00**, and profit **530.00**. Lot 1 is removed; Lot 2 retains **4 shares**. Cash increases by **1650.00**.

</details>

---

[Previous](SELL-STOCK-TUTORIAL.md) · [Learning path](SELL-STOCK-TUTORIAL.md) · [Next: Stage 2](SELL-STOCK-02-DOMAIN-TEST.md)
