# HexaStock classroom demonstration

**Goal:** explain one complete sale and the boundaries that make it testable. Suggested duration: 30 minutes. Prepare Java 25; use the [start guide](../learning/START-HERE.md). Docker is needed for database integration tests, not the domain-only session.

![Six stops in 30 minutes, from the hexagon to CI](../../.gitbook/assets/read-demo-timeline.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/demo/diagrams/Rendered/demo-timeline.svg)

| Time | Demonstration | Ask learners to explain |
|---|---|---|
| 0–5 min | Original [hexagonal overview](../tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md) | Which arrows represent dependencies? |
| 5–12 min | [FIFO example](../tutorial/sellStocks/SELL-STOCK-03-FIFO.md) | Why do 12 sold shares have cost basis 1240? |
| 12–17 min | [Domain tests](../tutorial/sellStocks/SELL-STOCK-02-DOMAIN-TEST.md) | Which assertions check remaining state? |
| 17–23 min | [Application and persistence](../tutorial/sellStocks/SELL-STOCK-05-ORCHESTRATION.md) | Who decides, who coordinates, and who stores? |
| 23–28 min | [Integration evidence](../tutorial/testing/03-INTEGRATION-AND-ARCHITECTURE.md) | What can only a real adapter test establish? |
| 28–30 min | [CI and coverage](../../CI_DISCIPLINE_WALKTHROUGH.md) | What does a passing check still not prove? |

{% hint style="warning" %}

**Random prices.** Use a deterministic quote fixture when demonstrating exact amounts. The `mockfinhub` runtime adapter returns random prices; the trading integration tests use a fixed-price test adapter. Do not expect an arbitrary live quote to reproduce the tutorial's arithmetic.

{% endhint %}

For a comparison with layers, open the [instructor guide](https://github.com/alfredorueda/HexaStock/blob/main/doc/demo/DemoScript.MD) during the FIFO and persistence steps. Ask which object rejects a sale of 16 shares and which interface loads the portfolio on each branch.

For an optional adapter comparison, explain the `finhub`, `alphaVantage`, `mockfinhub`, and `demomarket` profiles. Real providers need their own configuration and can fail or return cached observations. Keep credentials outside the demonstration material.

Use the current [API reference](../stock-portfolio-api-specification.md) and [`doc/calls.http`](https://github.com/alfredorueda/HexaStock/blob/main/doc/calls.http) for request examples; `calls.http` [signs in](../frontend/02-SIGNING-IN.md) for you. To show the use cases in a browser, start the [front end](../frontend/FRONTEND.md). Run destructive database initialization only in a disposable teaching environment; the default JPA `create-drop` setting recreates the schema.

Show the coverage report from the run being demonstrated. Do not quote a fixed percentage or claim that coverage guarantees correct behavior. CI runs on its configured triggers; see [CI setup](../../CI_SETUP.md).

**Exit question:** if the database changes from JPA/MySQL to MongoDB, which business-rule tests should remain unchanged, and which adapter guarantees must be verified again?
