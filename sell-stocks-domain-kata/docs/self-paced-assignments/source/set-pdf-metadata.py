"""Copies a printed PDF, keeping only the document title in its metadata and adding
an outline (bookmarks): the title, then the ## and ### headings of the Markdown source.

The title comes from the front matter (title: "...") or, if there is none, from the
first level-1 heading.

Usage: python3 set-pdf-metadata.py <input.pdf> <output.pdf> <source.md>
Needs PyMuPDF (pip install pymupdf).
"""
import re
import sys

import fitz


def scrub(path):
    """Blanks the comment line in which the PDF library names itself, without moving
    a byte, so that the cross-reference offsets stay valid."""
    with open(path, "r+b") as f:
        head = f.read(256)
        start = head.find(b"% Written by ")
        if start >= 0:
            end = head.index(b"\n", start)
            f.seek(start)
            f.write(b"%" + b" " * (end - start - 1))


source, target, markdown = sys.argv[1:4]
text = open(markdown, encoding="utf-8").read()
front = re.search(r'\A---\n.*?^title:\s*"?(.*?)"?\s*$.*?^---$', text, re.S | re.M)
body = re.sub(r"```.*?```", "", text, flags=re.S)
headings = [(len(m.group(1)), re.sub(r"[`*_]", "", m.group(2)).strip())
            for m in re.finditer(r"^(#{1,3})\s+(.*?)\s*$", body, re.M)]
if front:
    title = front.group(1)
else:
    title = next((h for level, h in headings if level == 1), "")
sections = [(level, h) for level, h in headings if level > 1]

pdf = fitz.open(source)
# The printed text has curly quotes; the Markdown headings have straight ones.
straight = str.maketrans({"‘": "'", "’": "'", "“": '"', "”": '"'})
pages = [" ".join(page.get_text().translate(straight).split()) for page in pdf]


def page_of(heading, start):
    for number in range(start, len(pages)):
        if heading in pages[number]:
            return number
    return start


outline, page = [[1, title, 1]], 0
for level, heading in sections:
    page = page_of(" ".join(heading.split()), page)
    outline.append([level, heading, page + 1])
pdf.set_toc(outline)
pdf.set_metadata({"title": title, "author": "", "subject": "", "keywords": "", "creator": "", "producer": ""})
pdf.del_xml_metadata()
pdf.save(target, garbage=3, deflate=True)
scrub(target)
