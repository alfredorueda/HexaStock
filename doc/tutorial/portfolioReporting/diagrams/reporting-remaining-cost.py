#!/usr/bin/env python3
"""Draws reporting-remaining-cost: why the historical average price is not the cost of the shares left.

Standard library only. Writes Rendered/reporting-remaining-cost.svg and, when rsvg-convert is
installed, Rendered/reporting-remaining-cost.png (copy the PNG to .gitbook/assets/).
Run from anywhere: python3 doc/tutorial/portfolioReporting/diagrams/reporting-remaining-cost.py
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

NAME = "reporting-remaining-cost"
QUOTE, AVG = 125, "106.67"


def main():
    W = 860
    svg = Svg(W, 470)
    svg.title("Holdings performance / one report", "The 3 shares left cost $120, not $106.67")
    svg.text(W / 2, 92, "Buy 10 at $100 and 5 at $120, sell 12 at $130 (FIFO), current quote $125",
             15, INK_SOFT, anchor="middle")

    # ---- left: price ladder ------------------------------------------------------------
    top, bottom, pmin, pmax = 140, 420, 95, 135
    ax = 110

    def py(p):
        return bottom - (p - pmin) / (pmax - pmin) * (bottom - top)

    svg.line(ax, top - 6, ax, bottom + 4, LINE_SOFT, 2)
    for p in range(100, 135, 10):
        svg.line(ax - 5, py(p), ax, py(p), LINE_SOFT, 1.5)
        svg.text(ax - 10, py(p) + 5, f"${p}", 13, INK_SOFT, anchor="end")

    def mark(p, label, color, dash=None, bold=False, width=190):
        svg.line(ax, py(p), ax + width, py(p), color, 2.2 if bold else 1.6, dash)
        svg.add(f'<circle cx="{ax}" cy="{py(p):.1f}" r="5" fill="{color}"/>')
        svg.text(ax + width + 8, py(p) + 5, label, 15, color if color != LINE else INK,
                 "bold" if bold else "normal")

    keep_f, keep_b, keep_t = ROLE["domain"]
    warn_f, warn_b, warn_t = ROLE["warning"]
    mark(130, "sale price $130", LINE, "5 4")
    mark(125, f"quote ${QUOTE}", KEY, None, True)
    mark(120, "3 shares left, bought at $120", keep_b, None, True)
    mark(float(AVG), f"average purchase price ${AVG}", warn_b, "6 5")
    mark(100, "older lot $100: sold out", LINE, "5 4")

    # gap brackets: right (green) and wrong (red)
    def bracket(x, p1, p2, color, label):
        svg.path(f"M{x - 6},{py(p1):.1f} H{x} V{py(p2):.1f} H{x - 6}", color, 2.4)
        svg.text(x + 8, (py(p1) + py(p2)) / 2 + 5, label, 14, color, "bold")

    bracket(205, QUOTE, 120, OK, "+$5")
    bracket(255, QUOTE, float(AVG), ERR, "+$18.33")

    # ---- right: two cards ------------------------------------------------------------------
    cx, cw = 600, 236
    svg.rect(cx, 152, cw, 118, keep_f, keep_b, 1.8, rx=12)
    svg.text(cx + cw / 2, 180, "Unrealized gain", 15, keep_t, "bold", "middle")
    svg.text(cx + cw / 2, 206, "3 × ($125 − $120)", 15, INK, anchor="middle")
    svg.text(cx + cw / 2, 248, "$15.00", 30, TITLE, "bold", "middle")

    svg.rect(cx, 290, cw, 118, warn_f, warn_b, 1.8, rx=12, dash="7 5")
    svg.text(cx + cw / 2, 318, "Wrong: uses the average", 15, warn_t, "bold", "middle")
    svg.text(cx + cw / 2, 344, "3 × ($125 − $106.67)", 15, INK, anchor="middle")
    svg.text(cx + cw / 2, 386, "$54.99", 30, warn_t, "bold", "middle")
    svg.line(cx + 66, 372, cx + cw - 66, 372, warn_b, 2.5)

    svg.text(W / 2, 455, "Realized gain on the sale: 12 × $130 − (10 × $100 + 2 × $120) = $320.00",
             15, INK_SOFT, anchor="middle", style="italic")
    svg.save(Path(__file__).resolve().parent / "Rendered", NAME)


if __name__ == "__main__":
    main()
