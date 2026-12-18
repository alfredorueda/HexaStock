"""Copies a printed handout PDF, keeping only its title in the metadata and adding
an outline (bookmarks) built from the H1/H2/H3 headings of the Markdown source.

Usage: python3 finish-pdf.py <input.pdf> <output.pdf> <source.md>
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
text = re.sub(r"```.*?```", "", open(markdown, encoding="utf-8").read(), flags=re.S)
headings = [(len(m.group(1)), re.sub(r"[`*_]", "", m.group(2)).strip())
            for m in re.finditer(r"^(#{1,3})\s+(.*?)\s*$", text, re.M)]

pdf = fitz.open(source)
pages = [page.get_text() for page in pdf]


def page_of(title, start):
    words = title.split()
    for number in range(start, len(pages)):
        flat = " ".join(pages[number].split())
        if " ".join(words) in flat:
            return number
    return start


outline, page = [], 0
for level, title in headings:
    page = page_of(title, page)
    outline.append([level, title, page + 1])
pdf.set_toc(outline)
pdf.set_metadata({"title": headings[0][1] if headings else "", "author": "", "subject": "",
                  "keywords": "", "creator": "", "producer": ""})
pdf.del_xml_metadata()
pdf.save(target, garbage=3, deflate=True)
scrub(target)
