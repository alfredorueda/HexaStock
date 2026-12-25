# US-13: Register and Sign In

**Purpose:** Create an account and get the access token that every other request needs.

**Endpoints:** four requests under `/api/auth`, the only ones of the API that work without an access token. The default local base URL is `http://localhost:8081`.

| Request | Send | Receive | Errors |
|---|---|---|---|
| `POST /api/auth/register` | `email`, `displayName`, `password` | **201 Created** and the user | 400 `Invalid User Data`, 409 `Email Already Registered` |
| `POST /api/auth/sign-in` | `email`, `password` | **200 OK**, an access token and the cookie | 400 `Invalid User Data`, 401 `Invalid Credentials` |
| `POST /api/auth/refresh` | Only the cookie | **200 OK**, a new access token and a new cookie | 401 `Session Ended` |
| `POST /api/auth/sign-out` | Only the cookie | **204 No Content**; the cookie is removed | None |

Send these four requests **without** an `Authorization` header. Spring Security checks any token that it receives, so an expired one gets **401** `Sign In Required`, even when you are signing in. Swagger UI, `calls.http` and the Postman collection already leave it out.

## Request example

Register once:

```json
{
  "email": "alice@example.com",
  "displayName": "Alice",
  "password": "correct horse battery"
}
```

Then sign in with the same `email` and `password`.

## Acceptance criteria

The criterion identifiers are stable. Read these alongside the [error contract](../stock-portfolio-api-specification.md#1-global-error-contract).

- **US-13.AC-1:** Registering returns **201 Created** with `id`, `email` and `displayName`, and never the password.
- **US-13.AC-2:** Registering an e-mail address that already has an account returns **409**, title `Email Already Registered`. Capital letters make no difference.
- **US-13.AC-3:** An invalid e-mail address, a name that is empty or longer than 60 characters, or a password of fewer than 10 characters or more than 72 bytes returns **400**, title `Invalid User Data`. The `detail` says how to correct it.
- **US-13.AC-4:** Signing in returns **200 OK** with `accessToken`, `accessTokenExpiresAt`, `sessionExpiresAt` and `user`. The refresh token travels only in the cookie.
- **US-13.AC-5:** A wrong password and an unknown e-mail address give the same answer: **401**, title `Invalid Credentials`, and no cookie.
- **US-13.AC-6:** A refresh returns **200 OK** with a new access token and a new cookie.
- **US-13.AC-7:** A refresh without a good cookie returns **401**, title `Session Ended`. A refresh token that was replaced more than 10 seconds ago also ends the session.
- **US-13.AC-8:** Signing out returns **204**, ends the session and removes the cookie. Without a cookie, the answer is also 204.
- **US-13.AC-9:** Any other request without a valid access token returns **401**, title `Sign In Required`.

## Response example

The answer to sign-in and to refresh:

```json
{
  "accessToken": "eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9…",
  "accessTokenExpiresAt": "2026-01-15T10:10:00Z",
  "sessionExpiresAt": "2026-01-22T10:00:00Z",
  "user": {
    "id": "7d0f4c1e-3b52-4a7e-9a44-0c2f5d1b8e63",
    "email": "alice@example.com",
    "displayName": "Alice"
  }
}
```

Send the token with every other request:

```http
GET /api/portfolios
Authorization: Bearer eyJ0eXAiOiJKV1QiLCJhbGciOiJIUzI1NiJ9…
```

## Details and limits

The access token lasts **10 minutes** and the session **7 days**. The refresh token is in the cookie `hexastock_refresh`, with four protections:

- `HttpOnly`: no script can read it.
- `Secure`: it travels only over HTTPS.
- `SameSite=Strict`: another website cannot make the browser send it.
- `Path=/api/auth`: it goes only to these four requests.

{% hint style="info" %}

**You do not need the cookie to follow this book.** Some HTTP clients do not send a `Secure` cookie to `http://localhost`. When a request returns 401, sign in again.

{% endhint %}

The refresh token that was replaced last still works for 10 seconds, so that a page reloaded at a bad moment stays signed in. Signing out does not cancel an access token: it works until it expires, plus one minute for clocks that differ.

E-mail addresses are not confirmed, and passwords cannot be recovered. For the reasons behind the two tokens, read [Signing in, step by step](../frontend/02-SIGNING-IN.md).

## Trace to the code

`AuthRestController.register` → `RegistrationService.register` → `User.register`. The methods `signIn`, `refresh` and `signOut` → `SessionService` → `Session`. `SecurityConfig` checks the access token of every other request, and `SecurityProblems` writes the 401.

[Canonical Gherkin](https://github.com/alfredorueda/HexaStock/blob/main/doc/features/register-and-sign-in.feature) describes the examples. It is not executed by Cucumber; `@SpecificationRef` links selected JUnit tests to requirements and does not guarantee complete coverage.

Next: [API behavior and limits](BEHAVIOUR-AND-LIMITS.md) · [Back to the API reference](../stock-portfolio-api-specification.md)
