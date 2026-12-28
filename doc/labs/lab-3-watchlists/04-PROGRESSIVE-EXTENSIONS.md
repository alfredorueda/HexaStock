# 4. Optional alert extensions

**Goal:** extend the alert model without breaking the core. Start only when R1 to R6 pass their tests.

Each extension changes a contract. Keep its rules, schema changes and tests together, and list it in your team README.

## Percentage-drop alerts

> **Optional** · O1

A percentage-drop alert fires when the price has fallen at least a given percentage below a reference price. Each alert stores **its own reference price**, captured when the user creates it, and **its own drop percentage**. `StockPrice` has no previous close, so there is no single reference per ticker. Decide who gives the reference: the service asks market data for the price, or the client sends it.

```text
drop = 100 × (reference − observed price) / reference
```

For reference 200 and a 5% alert, the alert fires at 190 or below.

Rules to enforce and test:

* The reference is positive; the percentage is above 0 and below 100.
* The drop is computed **exactly, without rounding**: an alert exactly at the boundary fires. A division can produce endless decimals (try reference 30.00 and price 27.01), so find a comparison that needs no rounding.
* An exact duplicate is the same ticker, reference and percentage.
* Test just above, at and just below the boundary. For a reference of 200 and a drop of 5%, 190.01 is above the trigger price, 190.00 is exactly on it and 189.99 is below it.

You can model the two kinds as one alert type with optional fields, validated for allowed combinations, or as separate condition types that make invalid combinations hard to write. Either way, more than the domain changes: the mapping, the REST body, the route that removes one alert, the error table and the signal. Decide each one and write it in the README.

The alerts-that-fire query must now also return percentage alerts that fire at the observed price, each compared with its own reference. The filtering stays in the database, and the sentinel still loads no aggregate. Extend the contract tests with boundary cases.

## Cooldown and delivery state

> **Optional** · O2

In the core, an alert fires again in every cycle while the price stays low. A **cooldown** stops that: once an alert has fired, it is not sent again until its cooldown has passed.

* Each alert may carry its own cooldown, chosen by the user. Without one, a global default from configuration applies, for example `watchlist.alert.default-cooldown`.
* At exactly the end of the cooldown the alert is eligible again. Inject the `Clock` bean that `SpringAppConfig` already has, so tests control time.
* The alerts-that-fire query also **leaves out alerts that are still cooling down**, so only alerts that will really be sent come back.
* Give each alert a stable ID, so its delivery can be tracked.

**Keep delivery state apart from the aggregate**, for example in its own table keyed by alert ID. Saving a watchlist writes the whole aggregate, so a time stored inside it could be erased by any user edit. Reserving and recording a delivery are commands: put them behind their own delivery-state port, not inside the query port.

**Claim atomically.** For the same alert and cooldown window, only one of two concurrent workers may reserve the delivery. This is a guarantee about concurrent claims. A crash during external delivery is a separate failure case. Reading "not sent yet" and then writing "sent" lets both workers pass the check; the claim must succeed for exactly one of them. Test it with two workers.

The order of "send" and "record" decides which failure you accept:

![Send then record: a crash can duplicate delivery. Record then send: a crash can lose the notification](../../../.gitbook/assets/read-watchlist-delivery-failure-windows.png)

[Explore the detailed diagram (zoomable SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-3-watchlists/diagrams/Rendered/watchlist-delivery-failure-windows.svg)

A transactional outbox stores the intent to send in the same transaction as the claim, and a dispatcher retries it. Receivers still need to tolerate duplicates: an outbox alone does not give exactly-once delivery.

Also decide, and write in the README: what happens to a cooling-down alert after an edit or a deactivation, whether removing and re-adding an alert resets its cooldown, and how long delivery history is kept.

**Checkpoint:** test two workers claiming the same alert, and a crash right after an external send. State which duplicates or losses your design allows.

[Previous: persist, query and verify](03-PERSISTENCE-AND-TESTS.md) · Next: [review the design](MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md).
