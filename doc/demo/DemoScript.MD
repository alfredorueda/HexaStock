# Instructor guide for one sale in two architectures

The [current instructor guide on `main`](https://github.com/alfredorueda/HexaStock/blob/main/doc/demo/DemoScript.MD) covers both versions. Start with [the layered teaching branch](../../TEACHING-BRANCH.md). Here the rich JPA entities enforce the same sale rules as the plain Java domain objects on `main`. Both versions use tactical patterns from Domain-Driven Design.

Run `./mvnw test -Dtest=PortfolioTest,AggregateRootOnlyTest` on this branch to demonstrate the rules without a database.
