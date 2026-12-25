# CI handout PDFs

`CI_DEMO_SCRIPT.pdf` and `CI_DISCIPLINE_WALKTHROUGH.pdf` in the repository root are printed from the Markdown files of the same name. After you edit either Markdown file, rebuild both PDFs:

```bash
scripts/handouts/render.sh
```

You need pandoc 3, Google Chrome (set `CHROME` for another path or Chromium), the Mermaid CLI `mmdc` (set `MMDC` if it is not on the `PATH`) and Python 3 with PyMuPDF (`pip install pymupdf`).

| File | Role |
|---|---|
| `handout.html`, `handout.css` | Cover and page style (A4). The kata exercise PDFs have their own version, `assignment.html` and `assignment.css`, with small differences |
| `handout.lua` | Turns `mermaid` blocks into pictures, labels shell blocks, uses the first `#` heading as the title, and turns relative links into links to the file on GitHub |
| `mermaid.json` | Diagram theme and spacing |
| `finish-pdf.py` | Keeps only the title in the PDF metadata and adds bookmarks from the headings |
