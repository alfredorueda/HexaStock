#!/usr/bin/env python3
"""Draws watchlist-threshold-matches: which AAPL threshold alerts match an observed price.

Standard library only. Writes Rendered/watchlist-threshold-matches.svg and, when rsvg-convert is
installed, Rendered/watchlist-threshold-matches.png (copy the PNG to .gitbook/assets/).
Run from anywhere: python3 doc/labs/lab-3-watchlists/diagrams/watchlist-threshold-matches.py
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

NAME = "watchlist-threshold-matches"
THRESHOLDS = [130, 140, 150]
PRICES = [145, 128]
LO, HI = 122, 156


def main():
    W = 860
    svg = Svg(W, 380)
    svg.title("Watchlists / stage 1", "An alert matches when price ≤ threshold")
    svg.text(W / 2, 92, "AAPL alerts at 150, 140 and 130, checked against two observed prices", 15, INK_SOFT,
             anchor="middle")
    x0, x1 = 250, 820

    def px(p):
        return x0 + (p - LO) / (HI - LO) * (x1 - x0)

    hit_f, hit_b, hit_t = ROLE["domain"]
    miss_f, miss_b, miss_t = ROLE["external"]
    for r, price in enumerate(PRICES):
        y = 168 + r * 110
        matched = [t for t in THRESHOLDS if t >= price]
        svg.text(28, y - 4, f"Price {price}", 20, TITLE, "bold")
        svg.text(28, y + 20, "matches all three" if len(matched) == len(THRESHOLDS)
                 else "matches " + ", ".join(str(t) for t in sorted(matched, reverse=True)), 15, hit_t, "bold")
        # the axis and the matching zone: every threshold at or above the price
        svg.line(x0, y, x1, y, LINE_SOFT, 2)
        svg.rect(px(price), y - 14, x1 - px(price), 28, "#EAF6EE", "none", rx=4)
        svg.path(f"M{px(price):.1f},{y - 20} V{y + 20}", KEY, 3)
        svg.text(px(price), y - 28, str(price), 16, KEY, "bold", "middle")
        for t in THRESHOLDS:
            ok = t >= price
            svg.add(f'<circle cx="{px(t):.1f}" cy="{y}" r="10" fill="{hit_f if ok else miss_f}" '
                    f'stroke="{hit_b if ok else miss_b}" stroke-width="2"/>')
            svg.text(px(t), y + 36, str(t), 15, hit_t if ok else miss_t, "bold", "middle")
            if ok:
                svg.path(f"M{px(t) - 5:.1f},{y} l3.5,4 l6.5,-8", hit_t, 2.4)
            else:
                svg.path(f"M{px(t) - 4:.1f},{y - 4} l8,8 M{px(t) + 4:.1f},{y - 4} l-8,8", miss_t, 2)

    ly = 352
    svg.rect(150, ly - 14, 26, 18, "#EAF6EE", "none", rx=3)
    svg.text(184, ly, "thresholds at or above the price: these alerts match (equality too)", 14.5, INK_SOFT)
    svg.save(Path(__file__).resolve().parent / "Rendered", NAME)


if __name__ == "__main__":
    main()
