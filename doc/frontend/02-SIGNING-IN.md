---
description: Follow the two tokens, and see who checks what.
---

# 2. Signing in, step by step

**Time:** 15 min.

![The sign-in page of HexaStock](../../.gitbook/assets/frontend-sign-in.png)

[Open the full-resolution screenshot](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/.gitbook/assets/frontend-sign-in.png)

When Alice opens her portfolio, how does the server know who is asking? If you used signed tokens in IAL, look for the same idea in the access token below.

## Two tokens, two jobs

| | Access token | Refresh token |
|---|---|---|
| What it is | A signed JSON Web Token (JWT) with the user's ID | A long random secret |
| What it is for | Requests to protected endpoints | Asking for the next access token |
| How long it lasts | 10 minutes by default | Rotates on refresh. The session lasts 7 days by default |
| Where the browser keeps it | In a JavaScript variable that a reload clears | In an `HttpOnly` cookie whose value page JavaScript cannot read directly |

![Sign in and receive both tokens, send the access token with portfolio requests, and use the cookie to get a new pair](../../.gitbook/assets/frontend-two-tokens.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/frontend/diagrams/Rendered/frontend-two-tokens.svg)

The front end sends a bearer token when it asks for a portfolio. It leaves that header off the four `/api/auth` requests. On a reload the access token is gone, so the browser uses the cookie to get a new pair.

What if the server already rotated the cookie but the page reloaded before the response arrived? For 10 seconds, the session also accepts the refresh token it just replaced. A retry does not extend that window. Presenting an older token, or retrying too late, ends the session. A previously issued access token can still work until its expiry, subject to clock tolerance.

The database stores a password hash and refresh token fingerprints. It does not store the plaintext password or the refresh secret.

## Two questions before every sale

![First question: who are you? If the token is not valid, 401. Second question: is this portfolio yours? If not, 404. Then the domain applies its rules, and may answer 409](../../.gitbook/assets/frontend-two-questions.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/frontend/diagrams/Rendered/frontend-two-questions.svg)

1. **Who are you?** A technical question. Spring Security checks the token before any controller runs.
2. **Is this portfolio yours?** A question for the application. Every portfolio use case takes the signed-in user first. When a use case needs a particular portfolio, it calls `OwnedPortfolios.load`. Creating a portfolio sets the owner, and listing portfolios queries by owner.

```java
Portfolio load(UserId user, PortfolioId portfolioId) {
    return portfolioPort.getPortfolioById(portfolioId)
            .filter(portfolio -> portfolio.belongsTo(user))
            .orElseThrow(() -> new PortfolioNotFoundException(portfolioId.value()));
}
```

`Portfolio.sell(...)` takes no part in this. It knows nothing about tokens or users who sign in.

**Source to inspect:** [OwnedPortfolios.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/portfolio/application/service/OwnedPortfolios.java) and [SecurityConfig.java](https://github.com/alfredorueda/HexaStock/blob/main/src/main/java/io/github/alfredorueda/hexastock/bootstrap/SecurityConfig.java).

## Users have a hexagon of their own

Accounts and sessions are not part of a portfolio, so they live in a separate feature, `identity`. You already know its shape:

| Layer | In `identity` |
|---|---|
| Domain | `User`, `Session`, `EmailAddress`, `Password` |
| Inbound ports | `RegistrationUseCase`, `SessionUseCase` |
| Outbound ports | `UserPort`, `SessionPort`, `PasswordHasherPort`, `AccessTokenPort`, `RefreshSecretPort` |
| Adapters | REST controller, MySQL and MongoDB, and the ones that use Spring Security to hash passwords and sign tokens |

JWT is a detail behind `AccessTokenPort`. The portfolio feature identifies the caller by the shared value `UserId` without importing the identity feature.

{% hint style="warning" %}

**This is a learning application.** It does not confirm e-mail addresses, recover passwords or limit the number of attempts. In a production design, review account verification, recovery and abuse controls with your identity provider.

{% endhint %}

The reasons behind these choices are in [ADR-019](../architecture/adr/ADR-019-users-in-their-own-feature.md), and every request and error in [US-13](../api/US-13-REGISTER-AND-SIGN-IN.md).

## Checkpoint

Bob signs in and, by chance, learns the ID of Alice's portfolio. He sends `GET /api/portfolios/{that id}` with his own valid token. What does he receive, and why is it not **403 Forbidden**?

<details>

<summary>Check your answer</summary>

He receives **404**, title `Portfolio Not Found`, just as he would for a missing ID. If this API returned 403 only for existing portfolios owned by someone else, the difference would reveal which IDs exist. [HTTP allows 404 in this situation](https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.4).

The first question passes, because his token is genuine. The second one stops him: `belongsTo(bob)` is false, so `OwnedPortfolios` finds nothing for him.

</details>

---

[Previous](01-SCREENS-AND-USE-CASES.md) · [Back to the front end](FRONTEND.md)
