#!/usr/bin/env python3
"""Check original book diagrams and the optional large-print sale panels.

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
# Reference screenshots and community images have no matching SVG.
BITMAPS = {"herberto-graca-explicit-architecture", "frontend-domain-says-no",
           "frontend-alice-sale", "frontend-hero", "frontend-screen-to-use-case", "frontend-gallery",
           "frontend-sign-in", "tom-hombergs-hexagonal-architecture"}


def labels(svg):
    tree = ET.parse(svg)
    _, _, w, h = map(float, tree.getroot().get("viewBox").split())
    fonts = [float(node.attrib["font-size"]) for node in tree.iter("{http://www.w3.org/2000/svg}text")
             if "font-size" in node.attrib and "".join(node.itertext()).strip()]
    scale = min(1360/w, 800/h)
    return min(fonts)*768/w, median(fonts)*768/w, min(fonts)*scale, median(fonts)*scale


def figures():
    summary = (ROOT / "SUMMARY.md").read_text(encoding="utf-8")
    for path in re.findall(r"^ *\* \[.+?\]\(<?(.*?)>?\)", summary, re.M):
        page = ROOT / path
        content = page.read_text(encoding="utf-8")
        # The large-print walkthrough supplements the original sequences.
        if page.name == "TRACE-A-SALE-IN-BOTH-VERSIONS.md":
            visible = re.sub(r"<details>.*?</details>", "", content, flags=re.S)
            for branch in ("hexagonal", "layered"):
                if f"/trace-sale-{branch}.png)" not in visible:
                    raise ValueError(f"{path}: missing full {branch} sequence")
        for src in re.findall(r'(?:!\[.*?\]\(|<a href=")((?:\.\./)*\.gitbook/assets/[^")]+\.png)', content):
            png = (page.parent / src).resolve()
            if png.parent != ASSETS or not png.is_file():
                raise ValueError(f"{path}: missing {src}")
            yield png


def main():
    svgs = {p.stem: p for p in (ROOT / "doc").rglob("Rendered/*.svg") if p.parent != READING}
    svgs["kata-domain-class-diagram"] = (ROOT / "doc/extra-exercises/coding/sell-stocks-kata"
                                         / "docs/self-paced-assignments/spec/domain-class-diagram.svg")
    svgs.update({"read-"+p.stem: p for p in READING.glob("*.svg")})
    images = set(figures())
    failures = []
    # The time axis and lifelines are part of the concurrency lesson.
    for name in ("sell-two-sellers", "concurrency-jpa-lock-wait", "concurrency-mongo-retry",
                 "concurrency-lost-update", "mongodb-version-tracking"):
        if ASSETS / (name + ".png") not in images:
            failures.append(f"Missing concurrency diagram: {name}")
    for png in sorted(images):
        if png.stem in BITMAPS:
            continue
        svg = svgs[png.stem]
        if png.read_bytes() != svg.with_suffix(".png").read_bytes():
            failures.append(f"{png.name}: different PNG in Rendered")
        if svg.parent == READING:
            small, body, large_min, large_body = labels(svg)
            if small < 13.25 or body < 15.5 or large_min < 14 or large_body < 16:
                failures.append(f"{png.name}: check type sizes {labels(svg)}")
    if failures:
        raise SystemExit("\n".join(failures))
    print(f"{len(images)} distinct images checked, including {len(images & {ASSETS / (b+'.png') for b in BITMAPS})} bitmaps for manual review.")


if __name__ == "__main__":
    main()
