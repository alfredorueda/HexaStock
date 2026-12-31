---
description: Add an adapter for another stock price provider and prove that the core of HexaStock stays the same.
---

# Lab 1 · A new price provider

**Before class** · Use JDK 25, start Docker and run [00 - Check my environment](../LABS.md#public-checks) from a terminal or any Java IDE with Maven support. **All ten checks pass? Stop here until class.**

**During class** · Run `./mvnw test "-Dtest=Lab1Checks"` from the repository root (on Windows, use `.\mvnw.cmd`). The optional IntelliJ IDEA shortcut for ISD is **01 - Lab 1 - Price provider**.

The reference adapter passes all eight checks. For test option B ([step 5](#step-5-test-the-adapter)), copy `Lab1Checks` and adapt the provider setup.

<!-- handout: omit -->

**Where to start.** `Lab1Checks` tests the existing Finnhub adapter. Keep those eight tests green. For option A, write one adapter test with a fixed price. For option B, run `threeQuotesReachTheSale` in your adapted `MyProviderTest`. Check that your new provider receives the requests.

**When to ask for help.** If 00 fails, check JDK 25 and Docker. If you are stuck, show your teacher the first error and the **Results** line. A compilation error means the tests could not start.

<details>

<summary>Lab 1 · What do the eight green tests actually check?</summary>

| Method | Cases | What it checks with the existing provider |
| --- | --- | --- |
| `threeQuotesReachTheSale` | 1 | Two purchases and a sale use the three quotes. A failed sale leaves the portfolio unchanged. |
| `providerUnavailable` | 2 | HTTP 429 or 503 prevents the purchase. |
| `unusableQuote` | 4 | A missing, zero, too small or unreadable price prevents the purchase. |
| `badTickerStaysLocal` | 1 | Reject an invalid ticker before contacting the provider. |

</details>

<details>

<summary>Using IntelliJ IDEA in class? Find the optional Run shortcut</summary>

![Expand All Configurations beside the green Run button and select 01](../../../.gitbook/assets/intellij-lab-runs.jpg)

Open [Lab1Checks.java](https://github.com/alfredorueda/HexaStock/blob/main/src/test/java/io/github/alfredorueda/hexastock/portfolio/adapter/in/web/Lab1Checks.java) and use the green arrow beside one method to run or debug it. [Public checks and terminal commands](../LABS.md#public-checks).

</details>

<!-- handout: end-omit -->

**About 3 hours**, plus about an hour and a half of reading: [stages 4 to 9](../../tutorial/sellStocks/SELL-STOCK-04-HTTP-AND-PORTS.md) of the Sell Stock Deep Dive show the ports and adapters this lab uses.

{% hint style="info" %}

`main` has two adapters for real price providers. Your new adapter is the work of this lab: build it in your own copy of the repository.

{% endhint %}

**Goal:** Implement a **new outbound adapter** for market data that plugs into the existing port:

* `src/main/java/io/github/alfredorueda/hexastock/marketdata/application/port/out/StockPriceProviderPort.java`

…and demonstrate that the **domain and application core, as well as the existing REST controllers** remain unchanged.

## Context (what already exists in HexaStock)

HexaStock already has **two** implementations of the same outbound port (`StockPriceProviderPort`) that call external providers (plus `MockFinhubStockPriceAdapter` and `DemoMarketStockPriceAdapter`, which make up prices for demonstrations):

* **Finnhub adapter**
* **AlphaVantage adapter**

They are both **driven adapters** (outbound): the application calls them through the port, and the adapter calls an external HTTP API.

![A new adapter implements StockPriceProviderPort next to the Finnhub and Alpha Vantage adapters; portfolio and marketdata's service stay unchanged](../../../.gitbook/assets/lab-1-new-price-provider.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/labs/lab-1-price-provider/diagrams/Rendered/lab-1-new-price-provider.svg)

Your task is to add **another real-provider adapter**, using a different provider, with the same contract and behavior.

Note that `StockPriceProviderPort.fetchStockPrice(Ticker)` returns a `StockPrice` record containing a `Ticker`, a `Price` value object, and an `Instant`. Your adapter must construct this return value using the proper Value Objects.

**One port is enough.** Past prices have a port of their own, `ClosingPriceProviderPort`. `NoClosingPricesAdapter` already answers it for every profile except `demomarket`, so the application starts with your profile and you write nothing for it. Requests for past prices then answer 501, as they do with Finnhub.

## Provider options (examples)

Choose a currently available provider and check its official documentation for authentication, quote semantics and limits. A live subscription is not necessary for this lab: HTTP stubs can verify the adapter contract deterministically.

The selected provider must meet these criteria:
* it exposes a "latest price" endpoint,
* it authenticates via API key,
* it returns data you can map to your domain `StockPrice` model (which contains `Price` and `Ticker` value objects).

{% hint style="warning" %}

**A local demonstration is enough.** Choose a real provider and model its documented JSON in a local HTTP stub. You can complete this lab without a subscription or a real key. If you also try a live request, check the current plan first and use a US stock such as `AAPL`: many free plans have no other markets.

{% endhint %}

## What to deliver

### 1) Implement the new adapter class (and its package)

The adapter belongs to the `marketdata` feature, next to the existing adapters in `src/main/java/io/github/alfredorueda/hexastock/marketdata/adapter/out/provider/`. You can put it in that package or in a sub-package of it, for example:

* `io.github.alfredorueda.hexastock.marketdata.adapter.out.provider.twelvedata`
* or `...marketdata.adapter.out.provider.marketstack`
* or `...marketdata.adapter.out.provider.fmp`

Stay inside `marketdata.adapter.out.provider`. A package such as `marketdata.adapter.out.twelvedata` is not in the list of known layers, so ArchUnit rule 12 fails (see the [architecture map](../../architecture/ARCHITECTURE-MAP.md)).

Then implement the port:

```java
package io.github.alfredorueda.hexastock.marketdata.adapter.out.provider.twelvedata;

import io.github.alfredorueda.hexastock.marketdata.application.port.out.StockPriceProviderPort;
import io.github.alfredorueda.hexastock.marketdata.domain.StockPrice;
import io.github.alfredorueda.hexastock.shared.domain.Price;
import io.github.alfredorueda.hexastock.shared.domain.Ticker;
import java.time.Instant;

public class TwelveDataStockPriceProviderAdapter implements StockPriceProviderPort {

    @Override
    public StockPrice fetchStockPrice(Ticker ticker) {
        // 1) Call provider HTTP API
        // 2) Parse JSON response
        // 3) Map to domain Value Objects:
        //    Price price = Price.of(parsedPrice);
        //    return new StockPrice(ticker, price, Instant.now());
        // 4) Handle errors/rate limits in a consistent way
        throw new UnsupportedOperationException("TODO");
    }
}
```

Create the HTTP client with `RestClient.builder()`, as the existing adapters do. HexaStock has no `RestClient.Builder` bean to inject.

**Strict rule:**

* ✅ You may add new classes in the adapter layer
* ❌ You must NOT change the port interface
* ❌ You must NOT change the application services (`GetStockPriceService`, `PortfolioStockOperationsService`)
* ❌ You must NOT change the domain (`Portfolio`, `Holding`, `Lot`)
* ❌ You must NOT change the REST controllers
* ❌ You must NOT change `SpringAppConfig`: it already receives whichever adapter is active

This is the point of the lab: **only infrastructure changes**.

### 2) Add configuration to select the provider

Make it possible to switch providers without touching the core code. Use one of these approaches:

**Option A: Spring Profiles (recommended for teaching)**

* `application-finhub.properties` (the existing profile is spelled `finhub`)
* `application-alphaVantage.properties` (match the existing `alphaVantage` profile)
* `application-twelvedata.properties`

Put them in `src/main/resources`. Only the third file is required: the Finnhub and Alpha Vantage settings live in `application.properties` today, and they can stay there. Each adapter class is switched on by its `@Component` and `@Profile`. For this profile option, use both annotations with your own profile name. The property option below uses a different condition.

Then activate via:

* `./mvnw spring-boot:run -Dspring-boot.run.profiles=jpa,twelvedata` from the repository root, after `docker compose up -d --wait mysql` (keep a persistence profile active). In Windows PowerShell:

    ```powershell
    .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=jpa,twelvedata"
    ```

* or `--spring.profiles.active=jpa,twelvedata` when launching the packaged application

**Option B: Property-based selection**

* `stock.price.provider=twelvedata`

Put `@ConditionalOnProperty(name = "stock.price.provider", havingValue = "twelvedata")` on the new adapter instead of `@Profile`. Keep the existing adapters on their profiles so the Finnhub checks still work. With this property, activate only a persistence profile. A file named `application-twelvedata.properties` will not load just because this property is set, so supply the URL and key separately.

Give the property when you start the application:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=jpa \
  -Dspring-boot.run.arguments=--stock.price.provider=twelvedata
```

In Windows PowerShell, use `.\mvnw.cmd`, write everything on one line and put quotes around each `-D` option. Do not write the property in `application.properties` or export it as an environment variable: the tests use the `mockfinhub` profile, so they would find two active adapters and fail.

Your final result must allow:

* Finnhub (existing)
* AlphaVantage (existing)
* Your new provider (new)

### 3) API key management (free-tier ready)

* Store the API key in an environment variable or an untracked local configuration file. Committed properties should contain placeholders, not credentials.
* When your adapter is selected, reject a missing or blank key at startup with a clear message. Verify that `jpa,mockfinhub` starts without that key and that each configuration activates exactly one `StockPriceProviderPort`. The existing adapters do not check it, so there is no example to copy. Do not copy their default value `your_key_here` either: with it, a missing key looks like a real one.

To set the variable, write `export TWELVE_DATA_API_KEY=your_key` before you start the application. In Windows PowerShell: `$env:TWELVE_DATA_API_KEY = "your_key"`.

### 4) Error handling contract (keep behavior consistent)

Your adapter must handle, at minimum:

* a well-formed ticker that the provider does not recognize, including an error encoded in a successful HTTP response,
* rate limit exceeded (HTTP 429 or provider-specific message),
* provider downtime or a network timeout.

**Deliverable:** a short note, in a file `LAB-1-NOTES.md` at the root of your copy, describing how your adapter translates those cases into exceptions used by the application (or a consistent exception strategy already present in the codebase).

Hint: the existing adapters throw `ExternalApiException` (`marketdata.domain`), and `MarketDataExceptionHandler` turns it into HTTP 503.

**An unusable price is also a provider error.** `Price.of` rejects zero, and a value that rounds to zero such as 0.004, with an exception that becomes 400. The user did nothing wrong, so catch it in your adapter and throw `ExternalApiException`. Do the same when the answer is not valid JSON. A malformed ticker is different: HexaStock rejects it with 400 before it calls your adapter.

### Step 5) Test the adapter

Write one of these. With either one, also test the three error cases in section 4 just above: each must end in the exception you chose.

**Option A · Adapter unit test with mocked HTTP**

* Use WireMock / MockWebServer. `FinhubStockPriceAdapterTest` (WireMock, tagged `fast`) is a good model.
* Run your test class in your IDE or use `./mvnw test "-Dtest=MyAdapterTest"`, replacing `MyAdapterTest` with your class name.
* Verify:

    * correct URL is called,
    * ticker is passed correctly,
    * response JSON is mapped correctly to `StockPrice` (containing `Price` and `Ticker` value objects).

**Option B: Add a dedicated full-stack test with a stubbed provider**

* Reuse the REST helpers and MySQL setup from `AbstractPortfolioRestIntegrationTest` (in `src/test/java/.../portfolio/adapter/in/web/`). The base class is package-private, so put your test in that package. It uses Testcontainers, so start Docker and run `./mvnw clean verify` (06).
* Activate your adapter instead of `mockfinhub`. The base class turns `mockfinhub` on, and profiles are inherited, so replace them: `@ActiveProfiles(value = {"test", "jpa", "twelvedata"}, inheritProfiles = false)`. If you select by property, use the profiles `test` and `jpa` only, and give the property in `@TestPropertySource`. Then point your adapter at a local HTTP stub with deterministic quotes.
* Do not import the `@Primary` fixed-price configuration from `PortfolioTradingRestIntegrationTest`: it would bypass your adapter.
* The base class registers a user and signs in before each test, so its helper methods already send an access token.
* If you copied `@Cacheable` from the other adapters, clear the cache `stockPrices` before you quote the same ticker at a new price. Otherwise the second quote returns the first price.
* Verify the same sell flow and financial result through HTTP, including the external-provider mapping.

Either test option earns the same credit. Use a local HTTP stub and a fictional key for the assessed run. Include a realistic success response and an error response in the format of your chosen provider. A live subscription is optional. Distinguish invalid input rejected before the provider call from a well-formed ticker that the provider cannot price. Record the expected error for each.

## See your prices in the running application

Start the application with the chosen profile or property. For the local run, set the base URL to the stub and supply a fictional key accepted by that stub. Every request about prices or portfolios needs a [signed-in user](../../frontend/02-SIGNING-IN.md). Choose one way:

* **Swagger UI**, at `http://localhost:8081/swagger-ui.html`. Send `POST /api/auth/register` and then `POST /api/auth/sign-in` with [your e-mail and password](../../api/US-13-REGISTER-AND-SIGN-IN.md#request-example). Copy the `accessToken` of the answer, press **Authorize** and paste it. `GET /api/stocks/AAPL` now answers with the price from your adapter.
* **[calls.http](https://github.com/alfredorueda/HexaStock/blob/main/doc/calls.http)**, with the HTTP Client of IntelliJ IDEA. Run the requests from top to bottom: the first two register and sign in, and the others create a portfolio, buy and sell.
* **The front end.** Start it as [its page](../../frontend/FRONTEND.md) says, but with your profile in place of `demomarket` (or, if you select by property, with the profile `jpa` alone and your property). Create an account and a portfolio, press **Buy or sell** and choose a stock: *Price now* comes from your adapter. Skip the step that brings a year of history, because it needs `demomarket`. The label *simulated data* under the logo is always there.

The access token lasts 10 minutes. If a request answers 401, sign in again. If you have restarted the application, register again first, because MySQL starts with empty tables.

{% hint style="info" %}

**Few calls in your free plan?** The front end can poll every 15 seconds. The existing external adapters use `@Cacheable`. The five-minute expiry comes from `spring.cache.caffeine.spec` in `application.properties`. Eviction or a restart can cause an earlier lookup.

{% endhint %}

## Check one sale with known prices

For either option, demonstrate the following sale through your adapter. With A, a short manual record in `LAB-1-NOTES.md` is enough. With B, point to the automated assertions. Start with a deposit of 10,000. Buy 10 AAPL at 100 and 5 at 120, then sell 12 at 150. Expect proceeds of 1,800, cost of 1,240, profit of 560, a balance of 10,200 and three shares left at 120. Check the three quote requests at the stub before loading the holdings. Inspect the remaining quantity and history after the sale. Reading holdings can fetch another quote, so keep the last stub response available.

**Does your adapter have `@Cacheable`?** Then the second purchase gets the first price. For a manual sale, start the application with the argument `--spring.cache.type=none`. With Maven, add `-Dspring-boot.run.arguments=--spring.cache.type=none`, or, if you select by property, `"-Dspring-boot.run.arguments=--stock.price.provider=twelvedata --spring.cache.type=none"`. In a test, clear the cache `stockPrices` before each new quote.

Now make the next quote fail. Show that the rejected sale creates no new movement. A malformed ticker rejected locally should never reach the provider. Include these observations alongside your error mapping.

## Proof of Hexagonal Architecture (mandatory explanation)

Write a short explanation (8–12 lines) in `LAB-1-NOTES.md`, answering:

1. What changed in the codebase?
2. What did not change? (name concrete packages/classes)
3. Why does the port make this possible?

Also run `./mvnw test -Dgroups=architecture` (05) and show that all architecture rules still pass.

Show also that the application really used your adapter. With test option A, show the requests that your stub received. With option B, show the test that counts them. Then say in one sentence what the architecture rules cannot prove.

## Success criteria

You can sell stocks using your new provider by changing only configuration (profile/property). The use cases and the domain behave exactly the same. `GetStockPriceService` fetches prices only through `StockPriceProviderPort`, and `PortfolioStockOperationsService` only through `GetStockPriceUseCase`. Neither knows the external API.

## Go further (optional)

Add a small "provider comparison" to `LAB-1-NOTES.md`:

* which endpoint you used,
* whether the free tier provides real-time or delayed price,
* what the call limits are.

---

## References

- Cockburn, Alistair. "Hexagonal Architecture." 2005. <https://alistair.cockburn.us/hexagonal-architecture/>

[The three labs](../LABS.md) · Next: [Lab 2 · Lot selection policies](../lab-2-lot-selection/LAB-2-LOT-SELECTION.md)
