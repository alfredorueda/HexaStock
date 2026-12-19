#!/usr/bin/env python3
"""Draws watchlist-missed-between-polls: a polling cycle cannot see a dip that happens between two polls.

Standard library only. Writes Rendered/watchlist-missed-between-polls.svg and, when rsvg-convert is
installed, Rendered/watchlist-missed-between-polls.png (copy the PNG to .gitbook/assets/).
Run from anywhere: python3 doc/labs/lab-3-watchlists/diagrams/watchlist-missed-between-polls.py
The price curve is illustrative, not market data.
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
import math

NAME = "watchlist-missed-between-polls"
THRESHOLD = 140
POLLS = [0, 1, 2, 3]          # minutes


def price(t):
    """Illustrative price: above the threshold at every poll, below it for a moment in between."""
    dip = 8.5 * math.exp(-((t - 1.5) / 0.16) ** 2)
    return 145 + 1.8 * math.sin(t * 2.1) - dip


def main():
    W = 860
    svg = Svg(W, 448)
    svg.title("Watchlists / stage 2 checkpoint", "A dip between two polls is never observed")
    svg.text(W / 2, 92, "Illustrative AAPL price, an alert at 140 and a scheduler that polls once a minute",
             15, INK_SOFT, anchor="middle")
    x0, x1, y0, y1, pmin, pmax = 110, 800, 360, 130, 132, 150

    def X(t):
        return x0 + t / 3 * (x1 - x0)

    def Y(p):
        return y0 - (p - pmin) / (pmax - pmin) * (y0 - y1)

    # axes
    svg.line(x0, y0, x1, y0, LINE_SOFT, 1.5)
    for p in (135, 140, 145, 150):
        svg.text(x0 - 12, Y(p) + 5, str(p), 13, INK_SOFT, anchor="end")
        svg.line(x0, Y(p), x1, Y(p), "#EEF2F6", 1)
    # matching zone below the threshold
    svg.rect(x0, Y(THRESHOLD), x1 - x0, y0 - Y(THRESHOLD), "#EAF6EE", "none", rx=0)
    svg.line(x0, Y(THRESHOLD), x1, Y(THRESHOLD), OK, 2, "7 5")
    svg.text(x1 - 6, Y(THRESHOLD) + 22, "price ≤ 140: the alert would match", 14, OK, "bold", "end")

    # curve, with the part below the threshold highlighted
    steps = 600
    pts = [(X(3 * i / steps), Y(price(3 * i / steps))) for i in range(steps + 1)]
    svg.path("M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in pts), LINE, 2.6)
    below = [(x, y) for x, y in pts if y > Y(THRESHOLD)]
    if below:
        svg.path("M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in below), ERR, 3.4)
        bx, by = max(below, key=lambda q: q[1])
        svg.text(bx + 20, by + 2, "match never observed", 15, ERR, "bold")

    # polls
    for t in POLLS:
        x, y = X(t), Y(price(t))
        svg.line(x, y0, x, y0 + 8, LINE, 1.5)
        svg.text(x, y0 + 26, f"poll {t + 1}", 14, INK, "bold", "middle")
        svg.add(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="7" fill="{PAPER}" stroke="{KEY}" stroke-width="3"/>')
        svg.text(x, y - 16, f"{price(t):.0f}", 14, KEY, "bold", "middle")
    svg.text(W / 2, 428, "Every observed quote is above 140, so no cycle reports this alert.", 14.5, INK_SOFT,
             anchor="middle", style="italic")
    svg.save(Path(__file__).resolve().parent / "Rendered", NAME)


if __name__ == "__main__":
    main()
