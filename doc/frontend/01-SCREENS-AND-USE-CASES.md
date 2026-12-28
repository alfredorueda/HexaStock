---
description: Find the use case behind every button.
---

# 1. Screens and use cases

**Time:** 10 min.

## Find the use case behind each button

![A portfolio on the screen, with a number on each part that calls a use case](../../.gitbook/assets/frontend-screen-to-use-case.png)

[Open the full-resolution screenshot](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/.gitbook/assets/frontend-screen-to-use-case.png)

| | On the screen | Request | Inbound port |
|---|---|---|---|
| 1 | Your portfolios, and the one you open | [`GET /api/portfolios`](../api/US-03-LIST-PORTFOLIOS.md), [`GET /api/portfolios/{id}`](../api/US-02-GET-PORTFOLIO.md) | `PortfolioLifecycleUseCase` |
| 2 | Move cash | [`POST …/deposits`](../api/US-04-DEPOSIT-FUNDS.md), [`POST …/withdrawals`](../api/US-05-WITHDRAW-FUNDS.md) | `CashManagementUseCase` |
| 3 | Buy | [`POST …/purchases`](../api/US-06-BUY-STOCKS.md) | `PortfolioStockOperationsUseCase` |
| 4 | Sell | [`POST …/sales`](../api/US-07-SELL-STOCKS.md) | `PortfolioStockOperationsUseCase` |
| 5 | Activity | [`GET …/transactions`](../api/US-08-GET-TRANSACTION-HISTORY.md) | `TransactionUseCase` |
| 6 | Holdings and gains | [`GET …/holdings`](../api/US-09-GET-HOLDINGS-PERFORMANCE.md) | `ReportingUseCase` |
| 7 | Value over time | [`GET …/value-history`](../api/US-11-GET-VALUE-HISTORY.md) | `ValueHistoryUseCase` |

Four more are on other screens: *New portfolio* ([US-01](../api/US-01-CREATE-PORTFOLIO.md)), the price lines of *Your stocks* on the home page ([US-12](../api/US-12-GET-CLOSING-PRICES.md)), *Price now* in the order form ([US-10](../api/US-10-GET-STOCK-PRICE.md)) and the sign-in page ([US-13](../api/US-13-REGISTER-AND-SIGN-IN.md)).

{% hint style="success" %}

**See it for yourself.** Open the developer tools of the browser (F12), choose the *Network* tab and buy one share. You will find the same request that you can send from Swagger UI.

{% endhint %}

## Alice sells 12 shares, now on the screen

Remember Alice from the [sale tutorial](../tutorial/sellStocks/SELL-STOCK-01-BEHAVIOUR.md)? She holds 10 shares bought at 100.00 and 5 bought at 120.00. She sells 12 at 150.00.

![A sale of 12 AAPL returns proceeds of 1800.00, a cost basis of 1240.00 and profit of 560.00.](../../.gitbook/assets/read-frontend-alice-sale.png)

[See the original screen and response](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/.gitbook/assets/frontend-alice-sale.png)

The front end does not calculate the profit. It shows the three numbers that `Portfolio.sell(...)` returned. For this picture the price provider was fixed; with `demomarket` you will get other prices.

## What if Alice asks for 100?

![Holding rejects a sale of 100 when Alice owns 15. The API returns 409 and the screen shows the error.](../../.gitbook/assets/read-frontend-domain-says-no.png)

[See the original screen and response](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/.gitbook/assets/frontend-domain-says-no.png)

The error on the screen was written in the domain. The full journey is in [Stage 8: trace failures](../tutorial/sellStocks/SELL-STOCK-08-ERRORS.md).

## Checkpoint

The form says "You hold 15 shares", so it already knows that 100 is too many. Why does it send the order anyway?

<details>

<summary>Check your answer</summary>

The rule belongs to the domain, and it should be written once. The number on the screen may also be old: Alice could have sold shares in another tab a second ago. Only the backend, with the portfolio loaded and protected, can decide.

A front end may warn the user early to be helpful. It must never be the only guard, because anybody can send a request without it.

</details>

---

[Previous](FRONTEND.md) · [Next: 2. Signing in, step by step](02-SIGNING-IN.md)
