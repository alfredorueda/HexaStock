#!/usr/bin/env python3
"""Draws reporting-approaches: where each holdings-report approach does its work.

Standard library only. Writes Rendered/reporting-approaches.svg and, when rsvg-convert is
installed, Rendered/reporting-approaches.png (copy the PNG to .gitbook/assets/).
Run from anywhere: python3 doc/tutorial/portfolioReporting/diagrams/reporting-approaches.py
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

NAME = "reporting-approaches"
ROWS = [  # name, status, implemented?, database work, rows that cross, Java work
    ("A · In memory", "on main", True, "load the portfolio and", "all T transactions", "T rows",
     "HoldingPerformanceCalculator", "one pass over the history"),
    ("B · Query side", "lesson 3", False, "GROUP BY ticker:", "the final metrics", "K rows",
     "assemble the report", "check numeric semantics"),
    ("C · Raw sums", "lesson 3", False, "GROUP BY ticker:", "raw totals only", "K rows",
     "domain finalizer", "divides and rounds in Java"),
    ("Projection", "lesson 4", False, "rows kept up to date", "on every write", "K rows",
     "read the projection", "check its freshness"),
]


def main():
    W = 860
    svg = Svg(W, 520)
    svg.title("Holdings performance / approaches", "Where is the report calculated?")
    svg.text(W / 2, 92, "T = transactions in the history   ·   K = tickers in the history (K is much smaller)",
             15, INK_SOFT, anchor="middle")
    db_f, db_b, db_t = ROLE["external"]
    jv_f, jv_b, jv_t = ROLE["domain"]
    svg.text(305, 132, "DATABASE", 13, db_t, "bold", "middle", spacing=1)
    svg.text(492, 132, "RESULT SIZE", 13, INK_SOFT, "bold", "middle", spacing=1)
    svg.text(712, 132, "JAVA", 13, jv_t, "bold", "middle", spacing=1)

    for i, (name, status, done, d1, d2, rows, j1, j2) in enumerate(ROWS):
        y = 148 + i * 86
        svg.text(28, y + 30, name, 18, TITLE, "bold")
        if done:
            svg.rect(28, y + 42, 96, 24, ROLE["domain"][0], ROLE["domain"][1], 1.4, rx=12)
            svg.text(76, y + 59, "on main", 13, ROLE["domain"][2], "bold", "middle")
        else:
            svg.rect(28, y + 42, 140, 24, PAPER, LINE_SOFT, 1.4, rx=12, dash="4 3")
            svg.text(98, y + 59, f"proposed · {status}", 12.5, INK_SOFT, "bold", "middle")
        dash = None if done else "7 5"
        svg.rect(205, y + 8, 200, 62, db_f, db_b, 1.6, rx=10, dash=dash)
        svg.text(305, y + 34, d1, 15, INK, anchor="middle")
        svg.text(305, y + 55, d2, 15, INK, "bold", anchor="middle")
        thick = 14 if rows.startswith("T") else 3
        color = ROLE["warning"][1] if rows.startswith("T") else KEY
        svg.line(420, y + 39, 552, y + 39, color, thick, arrow=False)
        svg.path(f"M552,{y + 39 - max(thick, 8)} L570,{y + 39} L552,{y + 39 + max(thick, 8)} z", color, 1,
                 fill=color)
        svg.text(492, y + 26 - (thick / 2 if thick > 8 else 0), rows, 15, color, "bold", "middle")
        svg.rect(586, y + 8, 252, 62, jv_f, jv_b, 1.6, rx=10, dash=dash)
        svg.text(712, y + 34, j1, 15, INK, "bold", "middle")
        svg.text(712, y + 55, j2, 14, INK_SOFT, anchor="middle")

    svg.text(W / 2, 506, "In every approach the quotes still come from marketdata, through GetStockPriceUseCase.",
             15, INK_SOFT, anchor="middle", style="italic")
    svg.save(Path(__file__).resolve().parent / "Rendered", NAME)


if __name__ == "__main__":
    main()
