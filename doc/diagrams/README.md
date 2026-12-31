# Maintain diagrams for GitHub and GitBook

Editable PlantUML sources and their SVG/PNG renders should describe the same behavior. The book uses PNG copies under `.gitbook/assets`; SVG links provide a full-size view. Preserve each image's aspect ratio: do not force both width and height.

## Reading the diagrams

Keep the complete diagram in the chapter. For concurrent requests, keep the time axis or lifelines so readers can see which operations overlap, wait or retry. Check the figure in the page and in the enlarged viewer before changing it.

The [sale comparison](../learning/TRACE-A-SALE-IN-BOTH-VERSIONS.md) also offers a large-print walkthrough in a disclosure. To update those five optional panels, edit [sale.txt](https://github.com/alfredorueda/HexaStock/blob/main/doc/diagrams/reading/sale.txt) and run `python3 doc/diagrams/reading/render.py` with `rsvg-convert` installed. This leaves both original sequences intact.

Run `python3 scripts/check-book-figures.py` to check the book copies and the label sizes of the large-print panels.

## Sources and exceptions

For a source `name.puml`, keep `Rendered/name.svg` and `Rendered/name.png` beside it. Shared styles may be included from another directory. The attributed community images are separate source images, not generated PlantUML artifacts. Preserve their attribution and natural proportions.

## Visual language

Every PlantUML diagram includes one shared style, [`style/hexastock-style.puml`](style/hexastock-style.puml), and tags each element with its role. The role sets the color, so a port or an adapter looks the same on every page. The tag itself is not printed.

![HexaStock diagram legend: one color per role, and the arrow styles for calls, source dependencies, implementations, errors and key arrows](../../.gitbook/assets/hexastock-legend.png)

[Open the full-size legend (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/diagrams/style/Rendered/hexastock-legend.svg)

| Tag | Color | Use it for |
| --- | --- | --- |
| `<<domain>>` | green | aggregates, entities, value objects, domain rules |
| `<<application>>` | blue | application services that run the use cases |
| `<<port>>` | white, thick blue border, pill shape | inbound and outbound port interfaces |
| `<<adapter_in>>` | orange | REST controllers, schedulers, exception handlers |
| `<<adapter_out>>` | purple | persistence, security and quote-provider adapters |
| `<<external>>` | gray | databases, external APIs, the client |
| `<<feature>>` | slate blue | another feature seen from outside (a `hexagon` works well) |
| `<<bootstrap>>` | dark slate | the composition root |
| `<<test>>` | teal | tests and fixtures |
| `<<warning>>` | red | errors, forbidden dependencies, defects |
| `<<highlight>>` | yellow | the one result the figure is about |

Use this convention for the architecture diagrams. A solid arrow (`-->`) is a call at run time. A dashed arrow (`..>`) is a source-code dependency, and `..|>` means "implements". Three tokens add color: `$OK` (green), `$ERR` (red) and `$KEY` (teal, thicker). Sequence diagrams take a color only, so use `$OK_COLOR`, `$ERR_COLOR` or `$KEY_COLOR` there. Put `$PROPOSED` after an element that is not built yet to give it a dashed border. `$title(kicker, text)` writes the small teal heading above the title.

```plantuml
@startuml my-diagram
!include ../../diagrams/style/hexastock-style.puml
$title("04 / PORTS AND ADAPTERS", "Who calls whom")

rectangle "REST adapter" as Rest <<adapter_in>>
rectangle "Use case\n(inbound port)" as In <<port>>
rectangle "Application service" as App <<application>>
rectangle "Watchlist" as W <<domain>> $PROPOSED

Rest --> In : calls
App ..|> In : implements
App -[$KEY]-> W : edits
@enduml
```

The `!include` path is relative to the source file. Activity diagrams color a step with a fill variable, for example `$WARN_FILL:throw ConflictQuantityException;`. Text stays dark on light fills, so it passes WCAG AA contrast. Color never carries meaning alone: keep the role in the label or the shape. `sell-style.puml` is kept so that older `!include` lines still work; it loads the shared style.

## Render only the diagrams you changed

![One source gives an SVG, a PNG and the book's asset copy](../../.gitbook/assets/figure-workflow.png)

[Open the full-size diagram (SVG)](https://raw.githubusercontent.com/alfredorueda/HexaStock/main/doc/diagrams/Rendered/figure-workflow.svg)

With Java, Graphviz, and a local PlantUML JAR available, run from the repository root. Replace `/path/to/plantuml.jar` with the actual installation:

```bash
java -jar /path/to/plantuml.jar -failfast2 -tsvg -o Rendered \
  doc/tutorial/sellStocks/diagrams/sell-domain-fifo.puml
java -jar /path/to/plantuml.jar -failfast2 -tpng -o Rendered \
  doc/tutorial/sellStocks/diagrams/sell-domain-fifo.puml
cp doc/tutorial/sellStocks/diagrams/Rendered/sell-domain-fifo.png \
  .gitbook/assets/sell-domain-fifo.png
```

The PlantUML sources have been rendered with different versions, including 1.2025.4 and 1.2026.2. Rendering with another version can change layout; inspect the output. The shared style sets 180 DPI. PlantUML has a default size limit of 4,096 pixels per dimension, so the largest reference diagrams set a lower DPI in their own source. Keep relative includes resolvable. Without a local PlantUML, `scripts/render-diagram.sh` renders one diagram with Docker, and `scripts/render-diagrams.sh` renders all of them, presentation resources included. Neither copies the PNG to `.gitbook/assets`.

There is no automatic diagram-rendering workflow in the current `.github/workflows` directory. Commit the source, both renders, and the GitBook PNG together after inspection.

## Publish a figure, not a linked thumbnail

Put the Markdown image on its own line and put its full-size link in a separate paragraph.

{% hint style="warning" %}

**Do not link the image itself.** Wrapping the image in a link (`[![...](...)](...)`) can make GitBook import it as an inline image, limited to 300 pixels, instead of a figure that fills the reading column.

{% endhint %}

Use a direct `raw.githubusercontent.com/alfredorueda/HexaStock/main/` link to the SVG, or to the original PNG when no vector source exists. This opens the image itself so readers can zoom without navigating GitHub's file interface. Keep the embedded image path relative to the page.

Check the GitBook preview after synchronization, then the published page after merging. Inspect desktop and narrow mobile widths: the whole diagram should fit proportionally, and its full-size link should load an image. Check long tables and code blocks by scrolling within them; the whole page should not overflow sideways. A successful synchronization check does not establish visual readability.

## Verify meaning and appearance

* Distinguish source dependency arrows from runtime interactions. An adapter's implementation dependency points toward its port.
* Check class names, cardinalities, amounts, error order, and proposed/current labels against the relevant contract.
* Inspect at book-column width as well as full size. Reduce participants or split a diagram when labels become too small.
* Avoid overlapping labels and relying on color alone. Give every image useful alternative text.
* Confirm the displayed PNG matches its `Rendered` copy and that full-size/source links resolve.

See [the sell-stock diagram guide](../tutorial/sellStocks/diagrams/README.md) for its scenario and shared style.
