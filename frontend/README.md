# HexaStock front end

A React application for the HexaStock API: user accounts, portfolios, orders, history and statistics. It is an experiment
that lives on its own branch; `main`, the book and the course labs do not depend on it.

## Run it

You need JDK 25, Docker and Node 22 or newer.

```bash
docker compose up -d mysql
export HEXASTOCK_SIGNING_KEY=$(openssl rand -base64 48)
export HEXASTOCK_SECURE_COOKIE=false
./mvnw spring-boot:run -Dspring-boot.run.profiles=jpa,demomarket
```

In another terminal:

```bash
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173> and create an account. Vite forwards `/api` to `http://localhost:8081`, so the browser sees one origin and the
backend needs no CORS configuration. To use another address, set `HEXASTOCK_API`.

The signing key proves that an access token is genuine, and each run may have a new one. The second variable lets every
browser keep the session cookie on `http://localhost`. With MySQL, stopping the application deletes its tables, accounts
included (`ddl-auto=create-drop`), so register again after a restart.

### Prices for a demonstration

`demomarket` is a price provider for showing the application. `mockfinhub` returns an unrelated random price on every
call, so gains jump by hundreds of dollars between two refreshes. With `demomarket` a price depends only on the ticker
and the moment: it wanders like a real one, two requests at the same moment agree, and the past is known, so the chart
of the value over time works. The levels are invented, not real quotes.

`finhub` and `alphaVantage` work too, with their keys, but only for current prices: without past ones that chart is not
shown.

### Fill a demonstration portfolio

```bash
npm run demo
```

Run it once, with MySQL and `demomarket`. In a few seconds it creates a user with two portfolios and a year of movements,
and prints the e-mail and the password to sign in with. That password is public (`scripts/demo-user.mjs`), so use it only
with disposable local data.

The command has two steps. `npm run seed` creates the data through the public API, which dates every movement "now".
`npm run seed:history` is a trick for demonstrations: in the MySQL container, it spreads the movements over the last
twelve months and gives each order the closing price of its new day.

## Check it

| Command                | What it does                                                                                                                         |
| ---------------------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| `npm run lint`         | ESLint, with no warnings allowed                                                                                                     |
| `npm test`             | Unit and component tests (Vitest, Testing Library)                                                                                   |
| `npm run build`        | Type check and production build                                                                                                      |
| `npm run e2e`          | Drives the running application in Chrome: three screen sizes, both themes, accessibility (axe), keyboard, several tabs and two users |
| `npm run generate:api` | Writes `src/api/schema.d.ts` again from the running application's `/api-docs`                                                        |

## Find your way

The folders follow the backend: business first, technology second.

| Folder                                        | What lives there                                                                                  |
| --------------------------------------------- | ------------------------------------------------------------------------------------------------- |
| `src/portfolio/model`                         | Valuation and statistics: plain functions over what the API returns, with most of the tests       |
| `src/portfolio/pages`, `components`, `charts` | The screens of a portfolio                                                                        |
| `src/trade`                                   | Order and cash forms                                                                              |
| `src/auth`                                    | Registering, signing in and out, and the session: where the tokens live and when they are renewed |
| `src/api`                                     | The generated types, the client, the queries and the translation of Problem Details               |
| `src/shared/ui`                               | The design system: tokens, buttons, fields, sheets, states                                        |
| `src/app`                                     | Routes and the frame around the pages                                                             |

Three decisions worth knowing:

- **No script can read what keeps you signed in.** The access token lives in memory (`src/auth/session.ts`) and lasts ten
  minutes. The refresh token is in an `HttpOnly` cookie and works once, so tabs take turns to use it. Nothing goes to
  `localStorage`, except the chosen theme.
- **The rules stay in the backend.** The forms warn when an order looks too large, but they still send it. The domain
  decides, and its answer (Problem Details) is shown as it comes.
- **The value over time is worked out, not stored.** The transactions say how much cash and how many shares there were
  on any day, and the price provider says how each day closed (`GET /api/portfolios/{id}/value-history`). The last point
  is the total on the page, so the two always agree.
