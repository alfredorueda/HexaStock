# Sources of the self-paced exercise PDFs

The four `exercise-N-self-paced-assignment.pdf` files in the folder above are built from the Markdown files here, and `../spec/sell-stocks-spec.pdf` from `../spec/sell-stocks-spec.md`. Edit the Markdown, then rebuild the PDFs.

| File | What it is |
|---|---|
| `exercise-1.md` … `exercise-4.md` | The text of each exercise. The front matter holds the title, subtitle and footer. |
| `assignment.html`, `assignment.css` | Page template and style shared by the five PDFs (A4). |
| `images/` | Figures used by the exercises. |
| `render.sh` | Builds the PDFs. |
| `title-from-h1.lua` | For the specification, which has no front matter: its first heading becomes the cover title. |
| `set-pdf-metadata.py` | Keeps only the title in the PDF metadata and adds bookmarks from the headings. |

## Rebuild

You need pandoc 3, Google Chrome (or Chromium) and Python 3 with PyMuPDF (`pip install pymupdf`).

```bash
./render.sh               # all four exercises and the specification
./render.sh exercise-4    # one exercise
./render.sh spec          # only the specification
```

Set `CHROME` if Chrome is not in the default macOS location, for example `CHROME=/usr/bin/chromium ./render.sh`.

## Writing conventions

* `::: question` … `:::` draws a reflection question box.
* `::: note` … `:::` draws a short side note.
* `::: checks` … `:::` around a table gives it the narrow "#" and wide "Yours" columns of a scoring table.
* ```` ```{label="Copy this block"} ```` draws a dark code box with a label. Add `.long` (```` ```{.long label="…"} ````) when the block may continue on the next page.
* In pipe tables, the number of dashes under each header sets the column width.
