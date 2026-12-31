# Stock Portfolio API Specification

**Goal:** find any endpoint, its user story and its acceptance criteria. This reference describes the REST behavior implemented on `main`: start with an account, a portfolio and cash, then purchases and sales. Each operation has its own short page; use-case and acceptance-criterion identifiers are unchanged.

Here “REST API” is shorthand for the resource-oriented HTTP interface. [Fielding’s uniform interface](https://ics.uci.edu/~fielding/pubs/dissertation/rest_arch_style.htm#sec_5_1_5) also requires hypermedia to guide application state transitions. HexaStock clients learn the available operations from the contract.

{% hint style="info" %}

**New to the project?** Follow [Start Here](learning/START-HERE.md) before using this as a reference. For an executable local exploration, use the [README setup](https://github.com/alfredorueda/HexaStock/blob/main/README.md#run-the-http-application) and [HTTP request collection](https://github.com/alfredorueda/HexaStock/blob/main/doc/calls.http).

{% endhint %}

{% hint style="warning" %}

**Sign in first.** Every request needs an access token, except the four of [US-13](api/US-13-REGISTER-AND-SIGN-IN.md) and the API documentation. `doc/calls.http` gets the token by itself. In [Swagger UI](http://localhost:8081/swagger-ui.html), register, sign in, copy `accessToken`, press **Authorize** and paste it.

{% endhint %}

![Sixteen endpoints: four on AuthRestController, ten on PortfolioRestController, two on StockRestController](../.gitbook/assets/api-endpoint-map.png)

[Open the full-size API map (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/api/diagrams/Rendered/api-endpoint-map.svg)

The local base URL is `http://localhost:8081`. [OpenAPI](https://github.com/alfredorueda/HexaStock/blob/main/doc/openapi.yaml) supplies the machine-readable shapes; the pages below explain behavior and limitations. `OpenApiContractTest` compares the response codes of each documented operation with the running `/api-docs`. Gherkin examples remain in their canonical feature files and are not executed by Cucumber.

## 1. Global Error Contract

Read [API errors and validation order](api/ERRORS.md) for the handled exception/status mappings. Four Problem Detail handlers (`PortfolioExceptionHandler`, `MarketDataExceptionHandler`, `IdentityExceptionHandler` and `SharedExceptionHandler`) cover specific application exceptions, not every framework or malformed-input failure.

## 2. User Stories

The examples below are independent, so use `doc/calls.http` to follow one portfolio from creation through a sale.

### 2.1 US-01 — Create Portfolio

`POST /api/portfolios` → [read the contract](api/US-01-CREATE-PORTFOLIO.md)

### 2.2 US-02 — Get Portfolio

`GET /api/portfolios/{id}` → [read the contract](api/US-02-GET-PORTFOLIO.md)

### 2.3 US-03 — List All Portfolios

`GET /api/portfolios` → [read the contract](api/US-03-LIST-PORTFOLIOS.md)

### 2.4 US-04 — Deposit Funds

`POST /api/portfolios/{id}/deposits` → [read the contract](api/US-04-DEPOSIT-FUNDS.md)

### 2.5 US-05 — Withdraw Funds

`POST /api/portfolios/{id}/withdrawals` → [read the contract](api/US-05-WITHDRAW-FUNDS.md)

### 2.6 US-06 — Buy Stocks

`POST /api/portfolios/{id}/purchases` → [read the contract](api/US-06-BUY-STOCKS.md)

### 2.7 US-07 — Sell Stocks

`POST /api/portfolios/{id}/sales` → [read the contract](api/US-07-SELL-STOCKS.md)

### 2.8 US-08 — Get Transaction History

`GET /api/portfolios/{id}/transactions` → [read the contract](api/US-08-GET-TRANSACTION-HISTORY.md)

### 2.9 US-09 — Get Holdings Performance

`GET /api/portfolios/{id}/holdings` → [read the contract](api/US-09-GET-HOLDINGS-PERFORMANCE.md)

### 2.10 US-10 — Get Stock Price

`GET /api/stocks/{symbol}` → [read the contract](api/US-10-GET-STOCK-PRICE.md)

### 2.11 US-11 — Get Value History

`GET /api/portfolios/{id}/value-history` → [read the contract](api/US-11-GET-VALUE-HISTORY.md)

### 2.12 US-12 — Get Closing Prices

`GET /api/stocks/{symbol}/closing-prices` → [read the contract](api/US-12-GET-CLOSING-PRICES.md)

### 2.13 US-13 — Register and Sign In

`POST /api/auth/register`, `/sign-in`, `/refresh` and `/sign-out` → [read the contract](api/US-13-REGISTER-AND-SIGN-IN.md)

## 3. Domain Model

`Portfolio` is the aggregate root; `Holding` and `Lot` are child entities. Financial transaction records are separate and refer to the portfolio by ID. The [shared vocabulary](tutorial/sellStocks/UBIQUITOUS-LANGUAGE.md) defines the terms, and [aggregate boundaries](architecture/aggregates/01-CONSISTENCY-BOUNDARY.md) explains their responsibilities and limits.

![Portfolio contains holdings and lots; Transaction is a separate historical aggregate](../.gitbook/assets/sell-domain-model.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/tutorial/sellStocks/diagrams/Rendered/sell-domain-model.svg)

[Diagram source](https://github.com/alfredorueda/HexaStock/blob/main/doc/tutorial/sellStocks/diagrams/sell-domain-model.puml).

## 4. Try It with the HTTP Request File

Use [doc/calls.http](https://github.com/alfredorueda/HexaStock/blob/main/doc/calls.http). It registers Alice, signs in, creates a portfolio, and reuses the access token and the portfolio ID in the requests that follow.

![One calls.http run: register, sign in, create, deposit, buy, sell, withdraw, then inspect](../.gitbook/assets/api-request-walk.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/api/diagrams/Rendered/api-request-walk.svg)

The random demonstration provider means sale amounts vary; use controlled quotes in automated tests for exact FIFO expectations.

## 5. Beyond the Baseline

- **Future evolutions:** the optional [API extensions](extra-exercises/coding/API-EXTENSIONS.md) exercises separate current behavior from filtering, pagination, quote-freshness and historical-allocation proposals. Fees and watchlists are not baseline API features; watchlists are [Lab 3](labs/lab-3-watchlists/LAB-3-WATCHLISTS.md).
- **Implementation notes and deviations:** [the behavior notes](api/BEHAVIOUR-AND-LIMITS.md) cover decimal rounding, timestamps, currency assumptions and known limitations. In particular, transaction `type` filtering is not implemented, transaction DTOs are flat, and report provider failures do not automatically become zero prices.
- **Follow-up issues:** the same [API extensions](extra-exercises/coding/API-EXTENSIONS.md) page lists concrete work without treating it as completed. Update requirements, OpenAPI, implementation and tests together when adopting one.
- **Open questions on US-07 Sell Stocks:** the former questions about invalid ticker syntax and full liquidation now have explicit baseline answers in [US-07](api/US-07-SELL-STOCKS.md). Use the review exercise on the [API extensions](extra-exercises/coding/API-EXTENSIONS.md) page to propose and justify a different contract.

Next: [Errors and validation order](api/ERRORS.md)
