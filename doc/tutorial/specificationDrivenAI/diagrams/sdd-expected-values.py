#!/usr/bin/env python3
"""Draws sdd-expected-values: the FIFO example of "Specify a small change", worked out by hand.

Standard library only. Writes Rendered/sdd-expected-values.svg and, when rsvg-convert is
installed, Rendered/sdd-expected-values.png (copy the PNG to .gitbook/assets/).
Run from anywhere: python3 doc/tutorial/specificationDrivenAI/diagrams/sdd-expected-values.py
"""
# ---- HexaStock chart kit (palette from doc/diagrams/style/hexastock-style.puml) ----
import shutil, subprocess
from pathlib import Path

INK, INK_SOFT, LINE, LINE_SOFT = "#1B2B3C", "#3F536A", "#566B84", "#B4C2D0"
PAPER, SURFACE, BRAND, TITLE = "#FFFFFF", "#F5F8FB", "#0A7584", "#102A43"
ROLE = {  # fill, border, text
    "domain": ("#DFF3E5", "#2E9A5C", "#155E35"),
    "application": ("#E1ECFB", "#3A76CF", "#1B4A90"),
    "port": ("#F6F9FF", "#3A76CF", "#1B4A90"),
    "adapter_in": ("#FFE8D0", "#E07A12", "#8A4300"),
    "adapter_out": ("#EEE6FC", "#8556D0", "#55309A"),
    "external": ("#EDF0F3", "#85929F", "#434F5C"),
    "feature": ("#E9F0F7", "#4F6F8F", "#30465C"),
    "bootstrap": ("#DCE3EB", "#3F5468", "#2B3B4D"),
    "test": ("#D8F1F2", "#11939A", "#0A5F64"),
    "warning": ("#FCE4DE", "#DA5741", "#9E2C1B"),
    "highlight": ("#FFF6B5", "#A68400", "#665000"),
}
OK, ERR, KEY = "#23884F", "#C8372D", "#0A7584"
FONT = "Helvetica, Arial, sans-serif"


def esc(t):
    return str(t).replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


class Svg:
    def __init__(self, width, height):
        self.w, self.h, self.parts = width, height, []

    def add(self, s):
        self.parts.append(s)

    def rect(self, x, y, w, h, fill, stroke="none", sw=1.4, rx=8, dash=None, extra=""):
        d = f' stroke-dasharray="{dash}"' if dash else ""
        self.add(f'<rect x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}" rx="{rx}" '
                 f'fill="{fill}" stroke="{stroke}" stroke-width="{sw}"{d}{extra}/>')

    def line(self, x1, y1, x2, y2, color=LINE, sw=1.5, dash=None, arrow=False):
        d = f' stroke-dasharray="{dash}"' if dash else ""
        m = f' marker-end="url(#arrow-{color[1:]})"' if arrow else ""
        self.add(f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{color}" '
                 f'stroke-width="{sw}"{d}{m} stroke-linecap="round"/>')
        if arrow:
            self.markers.add(color)

    def path(self, d, color=LINE, sw=1.5, fill="none", dash=None, arrow=False):
        da = f' stroke-dasharray="{dash}"' if dash else ""
        m = f' marker-end="url(#arrow-{color[1:]})"' if arrow else ""
        self.add(f'<path d="{d}" fill="{fill}" stroke="{color}" stroke-width="{sw}"{da}{m} '
                 f'stroke-linejoin="round" stroke-linecap="round"/>')
        if arrow:
            self.markers.add(color)

    def text(self, x, y, s, size=16, color=INK, weight="normal", anchor="start", style="normal", spacing=None,
             halo=None):
        ls = f' letter-spacing="{spacing}"' if spacing else ""
        hl = (f' stroke="{halo}" stroke-width="4" stroke-linejoin="round" paint-order="stroke"' if halo else "")
        self.add(f'<text x="{x:.1f}" y="{y:.1f}" font-family="{FONT}" font-size="{size}" fill="{color}" '
                 f'font-weight="{weight}" font-style="{style}" text-anchor="{anchor}"{ls}{hl}>{esc(s)}</text>')

    def rich(self, x, y, runs, size=16, anchor="start"):
        """runs: list of (text, color, weight)."""
        spans = "".join(f'<tspan fill="{c}" font-weight="{w}">{esc(t)}</tspan>' for t, c, w in runs)
        self.add(f'<text x="{x:.1f}" y="{y:.1f}" font-family="{FONT}" font-size="{size}" '
                 f'text-anchor="{anchor}" xml:space="preserve">{spans}</text>')

    def title(self, kicker, text, y=34):
        self.text(self.w / 2, y, kicker.upper(), 13.5, BRAND, "bold", "middle")
        self.text(self.w / 2, y + 30, text, 24, TITLE, "bold", "middle")

    markers = set()

    def save(self, out_dir, name, zoom=2):
        out_dir = Path(out_dir)
        out_dir.mkdir(exist_ok=True)
        defs = "".join(
            f'<marker id="arrow-{c[1:]}" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" '
            f'markerHeight="7" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="{c}"/></marker>'
            for c in sorted(self.markers))
        svg = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.w}" height="{self.h}" '
               f'viewBox="0 0 {self.w} {self.h}"><defs>{defs}</defs>'
               f'<rect width="100%" height="100%" fill="{PAPER}"/>' + "".join(self.parts) + "</svg>\n")
        svg_path = out_dir / f"{name}.svg"
        svg_path.write_text(svg, encoding="utf-8")
        if shutil.which("rsvg-convert"):
            subprocess.run(["rsvg-convert", "-z", str(zoom), "-o", str(out_dir / f"{name}.png"), str(svg_path)],
                           check=True)
        else:
            print("rsvg-convert not found: only the SVG was written")
# ---- end of chart kit ----

NAME = "sdd-expected-values"
LOTS = [("Older lot", 10, 100), ("Newer lot", 5, 120)]
SELL, PRICE = 12, 130


def main():
    W, U, GAP = 860, 34, 26
    svg = Svg(W, 430)
    svg.title("Specification-driven development / stage 1", "Work out the expected values first")
    svg.text(W / 2, 92, f"Two purchases, then sell {SELL} shares at {PRICE} using FIFO", 15, INK_SOFT,
             anchor="middle")

    sold_f, sold_b, sold_t = ROLE["highlight"]
    keep_f, keep_b, keep_t = ROLE["domain"]
    total = sum(q for _, q, _ in LOTS) * U + GAP
    x, y, left = (W - total) / 2, 150, SELL
    for name, qty, price in LOTS:
        take = min(left, qty)
        left -= take
        svg.text(x + qty * U / 2, y - 26, name, 14, INK_SOFT, "bold", "middle")
        svg.text(x + qty * U / 2, y - 8, f"{qty} shares at {price}", 15, INK, anchor="middle")
        for start, count, fill, border, tcol, label in ((0, take, sold_f, sold_b, sold_t, "sold"),
                                                       (take, qty - take, keep_f, keep_b, keep_t, "kept")):
            if count:
                svg.rect(x + start * U + 1, y, count * U - 2, 40, fill, border, 1.4, rx=6)
                for s in range(1, count):
                    tx = x + (start + s) * U
                    svg.add(f'<line x1="{tx:.1f}" y1="{y + 7}" x2="{tx:.1f}" y2="{y + 33}" stroke="{border}" '
                            f'stroke-opacity="0.35" stroke-width="1"/>')
                svg.text(x + (start + count / 2) * U, y + 26, f"{count} {label}", 16, tcol, "bold", "middle",
                         halo=fill)
        x += qty * U + GAP

    # four result cards
    cards = [
        ("Proceeds", f"{SELL} × {PRICE}", "1560", "highlight"),
        ("Cost basis", "10 × 100 + 2 × 120", "1240", "highlight"),
        ("Realized profit", "1560 − 1240", "320", "application"),
        ("Remaining position", "3 shares at 120", "360", "domain"),
    ]
    cw, ch, cg = 190, 132, 16
    cx = (W - (4 * cw + 3 * cg)) / 2
    for label, formula, value, role in cards:
        fill, border, tcol = ROLE[role]
        svg.rect(cx, 232, cw, ch, fill, border, 1.6, rx=12)
        svg.text(cx + cw / 2, 260, label, 15, tcol, "bold", "middle")
        svg.text(cx + cw / 2, 286, formula, 15, INK, anchor="middle")
        svg.text(cx + cw / 2, 334, value, 32, TITLE, "bold", "middle")
        cx += cw + cg
    svg.text(W / 2 + 2 * cw + 1.5 * cg - cw / 2, 384, "cost basis of what is left", 13, INK_SOFT, anchor="middle")
    svg.text(W / 2, 414, "Use these numbers to review generated tests: they come from the rule, not from the code.",
             15, INK_SOFT, anchor="middle", style="italic")
    svg.save(Path(__file__).resolve().parent / "Rendered", NAME)


if __name__ == "__main__":
    main()
