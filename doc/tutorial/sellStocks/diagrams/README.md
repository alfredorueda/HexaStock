# Sell Stock Learning Path Diagrams

The [learning path](../SELL-STOCK-TUTORIAL.md) and its companion pages use the diagrams and charts listed below.

The editable PlantUML sources load the shared HexaStock style, directly or through `sell-style.puml`. Each block is coloured by its role: green domain, blue application services, white ports with a thick blue border, orange inbound adapters, purple outbound adapters, grey external systems, slate features and teal tests. Red arrows mark exceptions and yellow marks the key result. Labels also describe each role, so colour is not the only distinction. See the [visual language](../../../diagrams/README.md#visual-language).

| Page | Figure | Source |
| --- | --- | --- |
| Learning path (hub) | Nine stages on the hexagon | `sell-journey-map.puml` |
| Stages 1–9 | “You are here” strip | `sell-path-1.puml` … `sell-path-9.puml`, sharing `sell-path-template.iuml` |
| 1 — Behaviour; Ubiquitous Language | Alice’s sale, lot by lot and in money | `sell-charts.py` → `sell-alice-sale` |
| 2 — Domain model; Ubiquitous Language; domain-only path | Domain model | `sell-domain-model.puml` |
| 3 — FIFO | The loop, one iteration per lot | `sell-charts.py` → `sell-fifo-lot-by-lot` |
| Domain-only path; US-07 | One sale, two FIFO steps | `sell-domain-fifo.puml` |
| 4 — Architecture | Dependency map | `sell-architecture-overview.puml` |
| 4 — HTTP | Request to port | `sell-http-to-port.puml` |
| 5 — Orchestration | Service steps | `sell-application-service.puml` |
| 5 — Responsibilities | Orchestrator and aggregate | `sell-orchestrator-vs-aggregate.puml` |
| 6 — Persistence | JPA adapter | `sell-persistence-adapter.puml` |
| 7 — Consistency | Two sellers, one wins | `sell-charts.py` → `sell-two-sellers` |
| 8 — Errors | Five checks in order | `sell-error-gates.puml` |
| 8 — Invalid quantity | Error sequence | `sell-error-invalid-quantity.puml` |
| 8 — Missing portfolio | Error sequence | `sell-error-portfolio-not-found.puml` |
| 8 — Overselling | Error sequence | `sell-error-sell-more-than-owned.puml` |
| 9 — Verification | What each test covers | `sell-charts.py` → `sell-test-scope` |
| Maximum sale percentage (extra exercise) | Proposed maximum-sale rule | `sell-charts.py` → `sell-max-sale-rule` |

## Update a diagram

Edit the source, render both formats, inspect the result, then synchronize the PNG used by GitBook. To draw a strip for a new stage, copy a `sell-path-N.puml` file and change `$STAGE`. Follow the [diagram maintenance commands](../../../diagrams/README.md). All diagrams were last rendered with PlantUML 1.2025.4 and Graphviz, with 180 DPI PNG output set in the shared style. Preserve relative includes when rendering. A shared-style change requires rerendering all diagrams that include it, including the architecture, reporting, rich/anemic, and watchlist figures.

The book embeds PNGs from `.gitbook/assets` using relative paths and descriptive alt text. Each figure links to its SVG for zooming; the table above names its source. The “you are here” strips are the exception: they are navigation, so they have short alt text and no full-size link. Commit the source, both rendered formats and the GitBook PNG together; the two PNG copies must be identical.

## Charts that show quantities

Figures that count shares, lots, money or test scope come from `sell-charts.py`. It uses the Python standard library only: it writes SVG with the HexaStock colours, then converts each SVG to PNG with `rsvg-convert -z 2`. From the repository root, run:

```bash
python3 doc/tutorial/sellStocks/diagrams/sell-charts.py
```

Then inspect the PNGs in `Rendered/` and copy them to `.gitbook/assets/`. The numbers are written in the script, so update them there if a scenario changes.

## Check semantics as well as layout

The successful sale uses 10 shares bought at 100.00, then 5 at 120.00, selling 12 at 150.00. Proceeds are 1800.00, cost basis 1240.00 and profit 560.00; 3 shares remain. The overselling diagram explicitly uses a separate error fixture: 10 available, 100 requested.

The architecture diagram shows source dependencies; the sequence diagrams show runtime interactions. The two-sellers chart shows the order of steps, not timing. The maximum-sale chart shows the rule proposed by the maximum sale percentage exercise, not current behaviour. A port and its implementation are not separate network calls. The persistence diagram distinguishes `save` from later flush/commit, and the error diagrams preserve the order of validation in `main`.

Other files in this directory support older companion chapters. They are not part of the staged path; update their consumers deliberately rather than assuming every diagram describes the same scenario.

## Community reference images

The Tom Hombergs and Herberto Graça diagrams in [Architecture Reference Diagrams](../HEXAGONAL-ARCHITECTURE-REFERENCE-DIAGRAMS.md) are preserved as original PNG files in `.gitbook/assets`. Embed them with standard Markdown and no fixed width or height: retaining a fixed height while the book constrains the width distorts their proportions. Their natural sizes are 1600 × 797 and 876 × 657 pixels, respectively. Keep the attribution and full-size links beside each image.
