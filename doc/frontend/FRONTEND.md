---
description: See the use cases at work in the browser.
---

# The front end

HexaStock also has a front end, made with React. Create an account, open a portfolio, buy and sell shares, and watch what happens.

![The home page of HexaStock on a computer, with the value of two portfolios, and one of the portfolios on a phone](../../.gitbook/assets/frontend-hero.png)

[Open the full-resolution screenshot](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/.gitbook/assets/frontend-hero.png)

This book is about the backend, so the chapter is short. Use the front end to **see the use cases working**. You can follow the rest of the book without it.

## Start it

You need JDK 25, Docker and Node 24 (26, and 22.22 or a later 22, also work).

{% stepper %}
{% step %}

### Start the backend

From the root of the project:

```bash
docker compose up -d --wait mysql
./mvnw spring-boot:run -Dspring-boot.run.profiles=jpa,demomarket
```

`demomarket` is a price provider for demonstrations. Its prices are invented, but they move smoothly and have a past, so the charts work.

Look for `Started HexaStockApplication`. In a fresh local MySQL database, Hibernate can report missing `holding` or `lot` tables while dropping the previous schema. Check that startup completes and tables are created. A missing table during an API request needs investigation.

{% endstep %}
{% step %}

### Start the front end

In another terminal:

```bash
cd frontend
npm ci
npm run dev
```

{% endstep %}
{% step %}

### Open it

Go to <http://localhost:5173> in Chrome, Edge or Firefox, and create an account. Use a fictional address such as `alice@example.com`. The application checks its format but sends no email. (For Safari, see the [front end's README](https://github.com/alfredorueda/HexaStock/blob/main/frontend/README.md#run-it).)

{% endstep %}
{% step %}

### Optional: bring a year of history

An empty portfolio has no charts. Use a disposable local MySQL database for this step. The script rewrites the demo account’s transaction dates and amounts using SQL. With `jpa,demomarket`, this command in a third terminal creates a user with two portfolios and a year of movements, and prints how to sign in:

```bash
cd frontend
npm run demo
```

{% endstep %}
{% endstepper %}

{% hint style="info" %}

**On Windows**, start the backend from PowerShell with `.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=jpa,demomarket"`. If PowerShell answers that running scripts is disabled, write `npm.cmd` in place of `npm`. **If you restart the backend**, create your account again: its tables are deleted when it stops.

{% endhint %}

## One more client

![The React front end, the requests you send yourself and the REST tests all call the same REST adapters, which call the use cases, which call the domain](../../.gitbook/assets/frontend-one-more-client.png)

[Open the full-size diagram](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/frontend/diagrams/Rendered/frontend-one-more-client.svg)

The front end stands outside the hexagon, next to Swagger UI and the REST tests. All of them send the same requests to the same controllers. You could replace React with a mobile app, and no Java class would change.

With a portfolio open, sign in to Swagger UI as the same user and buy a share. Return to the portfolio tab. While the page has focus it requests fresh data about every 15 seconds. The time it takes to see the change also depends on the network and server.

**Further reading** · Once the browser sends a sale request, who saves the result? [Compare the layered and hexagonal backends](../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md).

## Have a look around

![The statistics, the activity list, the dark theme and the buying form on a phone](../../.gitbook/assets/frontend-gallery.png)

[Open the full-resolution screenshot](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/.gitbook/assets/frontend-gallery.png)

The code is in the [`frontend`](https://github.com/alfredorueda/HexaStock/tree/main/frontend) folder. Its README explains how it is organized and how to test it.

---

Next: [1. Screens and use cases](01-SCREENS-AND-USE-CASES.md)
