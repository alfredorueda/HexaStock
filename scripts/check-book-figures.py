#!/usr/bin/env python3
"""Check embedded PNGs against their SVG and estimate labels in two desktop views.

These are editorial thresholds. They do not measure text in screenshots or
establish accessibility. Check actual GitBook rendering after publication.
"""
from pathlib import Path
import re
from statistics import median
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / ".gitbook/assets"
READING = ROOT / "doc/diagrams/reading/Rendered"
# Reference screenshots and a credited bitmap have no matching SVG.
BITMAPS = {"frontend-hero", "frontend-screen-to-use-case", "frontend-gallery",
           "frontend-sign-in", "tom-hombergs-hexagonal-architecture"}


def labels(svg):
    tree = ET.parse(svg)
    _, _, w, h = map(float, tree.getroot().get("viewBox").split())
    fonts = [float(node.attrib["font-size"]) for node in tree.iter("{http://www.w3.org/2000/svg}text")
             if "font-size" in node.attrib and "".join(node.itertext()).strip()]
    if svg.stem.startswith("home-card-"):
        return min(fonts)*247/w, median(fonts)*247/w, None, None
    scale = min(1360/w, 800/h)
    return min(fonts)*768/w, median(fonts)*768/w, min(fonts)*scale, median(fonts)*scale


def figures():
    summary = (ROOT / "SUMMARY.md").read_text(encoding="utf-8")
    for path in re.findall(r"^ *\* \[.+?\]\(<?(.*?)>?\)", summary, re.M):
        page = ROOT / path
        content = page.read_text(encoding="utf-8")
        for src in re.findall(r'(?:!\[.*?\]\(|<a href=")((?:\.\./)*\.gitbook/assets/[^")]+\.png)', content):
            png = (page.parent / src).resolve()
            if png.parent != ASSETS or not png.is_file():
                raise ValueError(f"{path}: missing {src}")
            yield png


def main():
    svgs = {p.stem: p for p in (ROOT / "doc").rglob("Rendered/*.svg") if p.parent != READING}
    svgs.update({"read-"+p.stem: p for p in READING.glob("*.svg")})
    images = set(figures())
    failures = []
    for png in sorted(images):
        if png.stem in BITMAPS:
            continue
        svg = svgs[png.stem]
        if png.read_bytes() != svg.with_suffix(".png").read_bytes():
            failures.append(f"{png.name}: different PNG in Rendered")
        small, body, large_min, large_body = labels(svg)
        if large_body is None:
            ok = small >= 14 and body >= 14
        else:
            ok = small >= 13.25 and body >= 15.5 and large_min >= 14 and large_body >= 16
        if not ok:
            failures.append(f"{png.name}: check type sizes {labels(svg)}")
    if failures:
        raise SystemExit("\n".join(failures))
    print(f"{len(images)} distinct images checked, including {len(images & {ASSETS / (b+'.png') for b in BITMAPS})} bitmaps for manual review.")


if __name__ == "__main__":
    main()
