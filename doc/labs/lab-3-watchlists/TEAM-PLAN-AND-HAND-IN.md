# Plan the team work and the hand-in

**Goal:** split the lab so that the four members of the team can work in parallel, and hand in one result that shows who did what.

> **Required** · R8

## Split by parts of the hexagon

A hexagon has natural seams: the ports. Agree on the port interfaces first, then each person can build one side of a port and test it against fakes.

| Part | Owns | Main pages |
|---|---|---|
| Domain and commands | `Watchlist`, `AlertEntry`, command use cases, domain tests | [1](01-WATCHLIST-COMMANDS.md) |
| REST | Controller, request and response bodies, ProblemDetail errors, REST tests and the local second notification channel | [1](01-WATCHLIST-COMMANDS.md) and [2](02-DETECTION-AND-PORTS.md) |
| Persistence and queries | JPA mapping, repository adapter, query adapter, indexes, contract tests | [3](03-PERSISTENCE-AND-TESTS.md) |
| Sentinel and notifications | `MarketSentinelUseCase`, scheduler, log adapter, channel selection and service test | [2](02-DETECTION-AND-PORTS.md) |
| Tests and architecture (shared) | Shared test fixtures, architecture rules, profiles, the README | [3](03-PERSISTENCE-AND-TESTS.md), [Review](MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md) |

Each of the first four parts has one owner. The two people handling HTTP and notifications agree on the notification port on day one and test channel failure together. Rebalance after the first working cycle if one part is taking longer. The last part is shared: each person keeps the architecture tests green for their own code, and one person edits the README.

{% hint style="info" %}

Write the ports **on day one**, together, with the types they name (`WatchlistId`, a first `Watchlist` with its `AlertEntry`, the query row and the signal) and the exceptions of the [error table](01-WATCHLIST-COMMANDS.md#the-rest-api). A port is a short interface; once it exists, the sentinel can run against a fake query port while the persistence person is still writing SQL.

{% endhint %}

**Merge the adapters before the code that needs them:** persistence, commands, REST, sentinel. The full-context tests in this project need a consistent set of beans for each active profile. A missing required dependency can prevent the context from starting. If a service with its `@Bean` method, a controller or the scheduler reaches `main` before the adapters behind its ports, the tests of `portfolio` fail too. Until then, test your part with fakes or `@WebMvcTest`.

## A suggested calendar

| Week | Team goal |
|---|---|
| 1 | Ports agreed; domain and its tests done; a first version of the repository adapter on `main`; the first REST route and the log adapter work |
| 2 | Persistence and both queries pass their contract tests; the sentinel runs one full cycle against MySQL; the second channel works |
| 3 | Optional items, the README justification, clean-up and hand-in |

In a two-week lab there is no week 3: do the work of week 2, the README and the tag in week 2, and skip the optional items. Finish R1–R8 before considering any extension. A complete core is a valid submission on its own.

## Work in git so that everyone's part is visible

**First, the team repository.** A clone of HexaStock still points to the original, where you cannot push. Ask your teacher how to create your copy, and give access to the four members and the teachers.

Grading looks at the **git history of each member**. Make that history honest and readable:

* Commit your own work under your own name and email. Do not commit for a teammate.
* Make small commits with short messages that say what changed.
* Work on short branches and merge through pull requests. Another member reviews each one.
* When you pair, mention your partner in the commit message.
* Never commit passwords, tokens or API keys. Read them from environment variables.

## What to hand in

{% stepper %}
{% step %}

### Check the build

Run [the public Lab 3 checks](../LABS.md#public-checks) separately. The standard build does not select `Lab3Checks` and `OpenApiContractTest` only covers the original API families. Confirm that `./mvnw clean verify` passes with Docker running, and the application starts with both the `jpa` and the `mongodb` profile (each one next to a price provider, for example `jpa,mockfinhub` and `mongodb,mockfinhub`). Without O3, demonstrate a signed-in 404 for watchlists and no scheduler under `mongodb`. With O3, run both storage contracts. Under `jpa` you have [seen a signal arrive](02-DETECTION-AND-PORTS.md#see-a-signal-arrive) in both channels.

{% endstep %}
{% step %}

### Write the team README

Create `TEAM-README.md` at the root of your repository with:

1. The members and the part each one owned.
2. How to run the lab: profile, notification channel, and the environment variables it needs.
3. The optional items you did, and where their tests are.
4. The design justification (R7), described on the [review page](MARKET-SENTINEL-ARCHITECTURAL-REVIEW.md).
5. Known limitations.

{% endstep %}
{% step %}

### Tag the commit

Tag the commit you hand in as `watchlists-handin` and push the tag. Teachers grade that commit.

{% endstep %}
{% endstepper %}

**Checkpoint:** before week 1 ends, each member can name the port they own and the test that proves their side of it.

[Lab 3 overview](LAB-3-WATCHLISTS.md) · Next: [model watchlist commands](01-WATCHLIST-COMMANDS.md).
