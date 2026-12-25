# Sources of the kata PDFs

The four exercises of the sell stocks kata are written in Markdown here and printed to the `exercise-N-self-paced-assignment.pdf` files in the folder above. The requirements, `../spec/sell-stocks-spec.md`, are printed to `../spec/sell-stocks-spec.pdf` with the same template. Edit the Markdown, then rebuild the PDFs.

| Exercise | Source | Figures |
|---|---|---|
| 1. Model the sale | `exercise-1.md` | `ex1-inside-out`, `ex1-aggregate-door`, `ex1-fifo-example` |
| 2. Put a hexagon around it | `exercise-2.md` | `ex2-hexagon`, `ex2-sell-sequence`, `ex2-rules` |
| 3. Plug in the web and the database | `exercise-3.md` | `ex3-adapters`, `ex3-two-models`, `ex3-tests` |
| 4. Two sales at the same time | `exercise-4.md` | `ex4-what-changes`, `ex4-race-before`, `ex4-race-after` |

| File or folder | What it is |
|---|---|
| `exercise-1.md` … `exercise-4.md` | The text of each exercise. The front matter holds the title, subtitle and footer. |
| `diagrams/` | The PlantUML source of every figure, one `exN-*.puml` per figure, in the shared HexaStock style. |
| `diagrams/Rendered/` | The PNG and SVG that PlantUML writes. |
| `images/` | Copies of the rendered PNGs. The exercises embed these. |
| `assignment.html`, `assignment.css` | Page template and style shared by the five PDFs (A4). |
| `render.sh` | Builds the PDFs. |
| `title-from-h1.lua` | For the specification, which has no front matter: its first heading becomes the cover title. |
| `set-pdf-metadata.py` | Keeps only the title in the PDF metadata and adds bookmarks from the headings. |

The roadmap of the four exercises, shown on the kata's book page, lives in `../../../diagrams/kata-four-exercises.puml`. Its PNG is copied to `.gitbook/assets/` at the root of the repository.

The class diagram of the specification lives in `../spec/domain-class-diagram.puml`. Students copy it into their own repository, so it does not include the shared style: it repeats the few style values it needs. Render it with `-tpng` and `-tsvg` in `../spec/`, and copy the PNG to `.gitbook/assets/kata-domain-class-diagram.png`. The specification PDF embeds `domain-class-diagram.png`.

## Rebuild a figure

Every diagram includes the shared style with a path relative to `diagrams/`:

```plantuml
!include ../../../../../../../diagrams/style/hexastock-style.puml
```

Use the role tags and arrow tokens of the [visual language](../../../../../../diagrams/README.md#visual-language): green domain, blue application and ports, amber inbound adapters, violet outbound adapters, gray outside systems. Then render and copy the PNG next to the text:

```bash
cd diagrams
java -jar plantuml.jar -tpng -o Rendered ex2-hexagon.puml
java -jar plantuml.jar -tsvg -o Rendered ex2-hexagon.puml
cp Rendered/ex2-hexagon.png ../images/
```

Open the PNG before you commit it: no overlapping labels, no cut text, no arrows that cross a box.

## Rebuild the PDFs

You need pandoc 3, Google Chrome (or Chromium) and Python 3 with PyMuPDF (`pip install pymupdf`).

The first command builds the four exercises and the specification, the second one exercise, and the third only the specification:

```bash
./render.sh
./render.sh exercise-4
./render.sh spec
```

Set `CHROME` if Chrome is not in the default macOS location, for example `CHROME=/usr/bin/chromium ./render.sh`.

After a rebuild, page through the PDF: a figure or a code box that jumps to the next page can leave a large gap. Change the figure width (`{width=70%}`) or mark the code box as `.long` to fix it.

## Writing conventions

* Every exercise has the same parts: the goal, "You start from", "You finish with" and the time; what the exercise adds, with a figure; why, in a few short paragraphs; numbered steps; the rules the build checks; "Check yourself"; what to hand in; "Talk about it in class"; "Where this is in HexaStock"; and what's next. Exercise 1 also introduces the whole kata and the requirements.
* Give students the boilerplate (a `pom.xml` fragment, imports, one example rule, one annotation), never the domain or service code they must write.
* The running example is Alice's sale: 12 AAPL at 150.00 from the lots 10 @ 100.00 and 5 @ 120.00, so proceeds 1800.00, cost basis 1240.00 and profit 560.00.
* `::: question` … `:::` draws a box for a class discussion question.
* `::: note` … `:::` draws a short side note.
* `::: checks` … `:::` around a table gives it the narrow "#" and wide "Yours" columns of a scoring table.
* ```` ```{label="Copy this block"} ```` draws a dark code box with a label. Add `.long` (```` ```{.long label="…"} ````) when the block may continue on the next page.
* `![Caption](images/ex1-inside-out.png){width=64%}` places a figure with its caption; the width is a share of the text width.
* In pipe tables, the number of dashes under each header sets the column width.
* Links to the book and to HexaStock's code point to `https://github.com/alfredorueda/HexaStock/blob/main/...`, so they work from a printed or downloaded PDF.
