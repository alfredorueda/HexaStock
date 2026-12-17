"""Copies a PDF, keeping only the document title (taken from the Markdown front matter) in its metadata.

Usage: python3 set-pdf-metadata.py <input.pdf> <output.pdf> <source.md>
Needs PyMuPDF (pip install pymupdf).
"""
import re
import sys

import fitz

source, target, markdown = sys.argv[1:4]
match = re.search(r'^title:\s*"?(.*?)"?\s*$', open(markdown, encoding="utf-8").read(), re.MULTILINE)
title = match.group(1) if match else ""

pdf = fitz.open(source)
pdf.set_metadata({"title": title, "author": "", "subject": "", "keywords": "", "creator": "", "producer": ""})
pdf.del_xml_metadata()
pdf.save(target, garbage=3, deflate=True)
