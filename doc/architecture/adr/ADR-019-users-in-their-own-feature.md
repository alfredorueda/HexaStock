# ADR-019: Keep users in their own feature, with short access tokens and a rotating refresh cookie

## Status

Accepted. Adds a third feature to the layout of [ADR-017](ADR-017-feature-first-packages-in-one-maven-module.md).

## Context

A portfolio is private, so the application must know who is calling. The front end is a React application: if an attacker manages to run a script in the page, that script can read whatever the page can read. And passwords and tokens have nothing to do with FIFO or cash, so the portfolio rules should not know them.

## Decision

1. **A feature called `identity`.** Its domain has two small aggregates, `User` and `Session`. Hashing passwords and signing tokens are details behind outbound ports, which `adapter.out.security` implements with Spring Security.
2. **`portfolio` knows the owner by `UserId`.** Neither feature imports the other. Both import `UserId` and `DomainException` from `shared.domain` and `RetryOnWriteConflict` from `shared.application`.
3. **A short access token.** It is a signed JWT with the user's id. By default it lasts 10 minutes and travels in the `Authorization` header. The server checks it without reading the database, and the front end keeps it only in memory.
4. **A refresh token that rotates.** The browser sends an `HttpOnly`, `SameSite=Strict` cookie scoped to `/api/auth`. Each successful refresh issues a new secret. A reload can repeat a request, so the session accepts the immediately preceding token for 10 seconds after replacement. A retry does not restart the timer. The database stores fingerprints of the current and, when present, previous secrets. By default the session expires 7 days after sign-in.
5. **Every portfolio use case receives the user first.** ArchUnit rule 14 checks it. For operations on an existing portfolio, `OwnedPortfolios.load` checks ownership. A stranger gets the same 404 as for a missing portfolio.

See [signing in, step by step](../../frontend/02-SIGNING-IN.md).

## Alternatives considered

* **Tokens in `localStorage`.** Simple, but any script that runs in the page can read them and send them away.
* **Server sessions only.** One cookie, and signing out takes effect at once. But the server must look up the session for every request.
* **An external identity provider.** A common choice in production: it brings e-mail confirmation and password recovery. Here it would be one more server to start, and it would hide the part that students can read.
* **Users inside `portfolio`.** Fewer packages, but the two change for different reasons, and a feature such as watchlists would depend on `portfolio` only to know its user.

## Consequences

**Positive:**

* `Portfolio.sell(...)` and its tests know nothing about tokens or passwords.
* A new feature can use `UserId` without importing account details. It still has to enforce ownership on reads and writes.
* Reusing a refresh token outside the permitted retry window ends that session. Within the window, the server cannot distinguish a legitimate retry from a second caller using the same token.

**Negative:**

* To try the API by hand you must register and sign in first.
* **Signing out does not cancel an access token.** It deletes the session, but the server checks the signature, the issuer and the dates of a token. A copy can still work for the remainder of its lifetime plus the clock tolerance.
* There is no e-mail confirmation, no password recovery and no limit of attempts. For a production deployment, assess abuse controls and account recovery against the threat model and decide whether an external provider should handle them.
* Session expiry is checked in the domain. The MongoDB adapter also uses a TTL index to remove expired sessions in the background. The MySQL adapter has no equivalent cleanup job.
* Without `HEXASTOCK_SIGNING_KEY`, each run signs with its own key. Several copies of the application need the same one.

## Repository evidence

* `src/main/java/io/github/alfredorueda/hexastock/identity`: the feature. `Session` holds the rotation rule; `RefreshCookie` builds the cookie.
* [`SecurityConfig`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SecurityConfig.java) and `SecurityProblems` in `bootstrap`: which requests need a token, and the 401 answer.
* [`OwnedPortfolios`](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/service/OwnedPortfolios.java): the check of the owner.
* Tests: `SessionTest`, `SessionServiceTest`, `AccessTokenTest`, `AuthRestIntegrationTest`, `PortfolioOwnershipTest`.

## Relation to other specifications

[US-13](../../api/US-13-REGISTER-AND-SIGN-IN.md) describes the four requests under `/api/auth` and their errors. [ADR-012](ADR-012-pessimistic-locking-for-aggregate-consistency.md) and [ADR-016](ADR-016-optimistic-locking-with-retry-for-mongodb-adapter.md) also protect a session when two renewals arrive at the same time.
