# 1. Model watchlist commands and their API

**Goal:** protect a watchlist's rules without Spring or a database, then expose its commands over HTTP.

## The aggregate and its rules

> **Required** · R1

A watchlist is a named list of alerts. An alert is a ticker plus a threshold price, and it **fires** when an observed price is **at or below** its threshold. A watchlist may hold several alerts for the same ticker. For AAPL thresholds 150, 140 and 130, a price of 145 fires only the 150 alert; a price of 128 fires all three.

![Price 145 matches only the 150 alert; price 128 matches all three](../../../.gitbook/assets/watchlist-threshold-matches.png)

[Open the full-size chart (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-3-watchlists/diagrams/Rendered/watchlist-threshold-matches.svg)

Put these types in the new `watchlist/domain` package ([where the code goes](LAB-3-WATCHLISTS.md#where-the-code-goes)):

| Proposed type | Responsibility |
|---|---|
| `WatchlistId` | Identity of one watchlist |
| `Watchlist` | Aggregate: ID, owner name, list name, active flag and its alerts |
| `AlertEntry` | Immutable ticker and positive threshold price |

Reuse `Ticker` and `Money` from `shared/domain`. `Money` accepts negative values in other contexts, so the alert itself must reject a threshold that is zero or negative. `Money` keeps two decimals, so 150 and 150.00 are the same threshold. The lab uses a single currency. The owner name is a label that the client sends: it is not the signed-in user, and this lab does not check whose watchlist it is.

Choose a collection that allows several alerts per ticker. A map from ticker to one alert would allow only one. An **exact duplicate** is the same ticker with the same threshold: reject it. Decide whether the aggregate returns a copy of its alerts or a read-only view, and say which in a comment.

| Command | Rule |
|---|---|
| Create | Owner and list name not blank; new ID; active; no alerts |
| Add alert | Positive threshold; reject an exact duplicate |
| Remove one alert | Match ticker and threshold; reject an alert that is not there |
| Remove all for a ticker | Reject when no alert has that ticker |
| Activate / deactivate | Repeating the current state succeeds |
| Delete | The watchlist must exist |

An application service loads the aggregate, calls one of its methods and saves it through `WatchlistRepositoryPort`. `SpringAppConfig` wires the service, following [ADR-015](../../architecture/adr/ADR-015-explicit-bean-wiring-via-configuration.md).

![Proposed watchlist command flow](../../../.gitbook/assets/watchlist-command-flow.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-3-watchlists/diagrams/Rendered/watchlist-command-flow.svg)

### Domain tests

> **Required** · R6

Test without Spring: blank names, zero and negative thresholds, an exact duplicate, the same ticker at two thresholds, removing one alert while the others stay, removing all alerts of a ticker, and activation twice in a row. Check that a rejected command leaves the watchlist unchanged. Tag the class `@Tag("fast")`; `./mvnw test -Dgroups=fast` runs it without Docker.

## The REST API

> **Required** · R2

A controller in `watchlist/adapter/in/web` calls the inbound use cases, never the services. Suggested routes:

| Command | Route | Success |
|---|---|---|
| Create | `POST /api/watchlists` | 201 and the new ID |
| Read | `GET /api/watchlists/{id}` | 200 with names, active flag and alerts |
| Delete | `DELETE /api/watchlists/{id}` | 204 |
| Add alert | `POST /api/watchlists/{id}/alerts` | 201 |
| Remove one alert | `DELETE /api/watchlists/{id}/alerts/{ticker}/{threshold}` | 204 |
| Remove all for a ticker | `DELETE /api/watchlists/{id}/alerts/{ticker}` | 204 |
| Activate | `PUT /api/watchlists/{id}/activation` | 204 |
| Deactivate | `DELETE /api/watchlists/{id}/activation` | 204 |

If you change a route, write the reason in your team README. A 204 response has no body.

### A complete example

Create a list with `POST /api/watchlists` and `{"ownerName":"Alice","name":"Savings"}`. A 201 response could be `{"id":"d8216567-43cb-4afe-bcc6-8a26b12dc624"}`. Use the actual ID in the following requests. Send `{"ticker":"AAPL","threshold":150.00}` to `POST /api/watchlists/{id}/alerts`. Read the list with `GET /api/watchlists/{id}` and expect a 200 response such as

```json
{
  "id": "d8216567-43cb-4afe-bcc6-8a26b12dc624",
  "ownerName": "Alice",
  "name": "Savings",
  "active": true,
  "alerts": [{"ticker": "AAPL", "threshold": 150.00}]
}
```

Repeat the addition with 150 and expect 409. Add 140 for the same ticker and expect 201. Removing the 150 alert leaves 140. Repeat that removal and expect 404. After deleting the list, a read returns 404. State any different field names in your README.

### Error responses

Errors use `ProblemDetail`, like the rest of HexaStock (see [API errors](../../api/ERRORS.md)). Invalid tickers and amounts already map to 400 through the shared handler. Add a watchlist handler for the rest:

| Situation | Status | Title |
|---|---|---|
| Watchlist not found | 404 | Watchlist Not Found |
| Alert to remove not found | 404 | Alert Not Found |
| Blank, missing or null owner or list name | 400 | Invalid Watchlist |
| Threshold missing, null, above your maximum, or not positive after rounding | 400 | Invalid Amount |
| Exact duplicate alert | 409 | Duplicate Alert |

Check missing values before constructing `Money`. After `HALF_UP` rounding, 0.004 becomes zero and is rejected, while 0.005 becomes 0.01. Ensure the stored decimal and domain agree. Test both outcomes and verify that rejection leaves the list unchanged.

### Call your routes

Every request needs an access token, and you have nothing to build for that: HexaStock already answers 401 `Sign In Required` to a request without one. In Swagger UI, register, sign in, copy the `accessToken`, press **Authorize** and paste it, [as in Lab 1](../lab-1-price-provider/LAB-1-NEW-PRICE-PROVIDER.md#see-your-prices-in-the-running-application). In an `.http` file, copy the first two requests of [calls.http](https://github.com/alfredorueda/HexaStock/blob/main/doc/calls.http), and give each request of yours the same `Authorization` line that the others have there.

### REST tests

> **Required** · R6

Test every route and every error row. Include a request without a token and assert 401. Grouped scenarios are fine. Follow the portfolio REST tests and check the status, the `title` and the body. Two helpers in `src/test` give your tests a signed-in user:

| Test | Model | Signed-in user |
|---|---|---|
| Controller alone, `@WebMvcTest` | `PortfolioRestControllerTest` | Put `@WithApiSecurity` and `@WithMockUser` on the class. Use `@WithAnonymousUser` on the 401 test so it overrides the class default. |
| Whole application, `@SpringBootTest` | `AbstractPortfolioRestIntegrationTest` | Call `ApiUser.signUp().useForEveryRequest()` before each test and `ApiUser.stopUsingAnyUser()` after it |

`AbstractPortfolioRestIntegrationTest` is package-private, so copy its set-up instead of extending it. If your controller exists only under the `jpa` profile, add `@ActiveProfiles("jpa")` to its `@WebMvcTest`. If the profile is inactive, the controller is missing from the test context. Even an authenticated request to the right URL can then return 404.

**Checkpoint:** adding AAPL at 150 twice fails with 409; adding it at 140 succeeds. Explain why using the ticker alone as the uniqueness key would break that rule.

[Team plan](TEAM-PLAN-AND-HAND-IN.md) · Next: [detect alerts and notify](02-DETECTION-AND-PORTS.md).
