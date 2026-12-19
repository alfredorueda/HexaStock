#!/usr/bin/env python3
"""Draws watchlist-delivery-failure-windows: where a crash duplicates or loses a notification.

Standard library only. Writes Rendered/watchlist-delivery-failure-windows.svg and, when rsvg-convert
is installed, Rendered/watchlist-delivery-failure-windows.png (copy the PNG to .gitbook/assets/).
Run from anywhere: python3 doc/labs/lab-3-watchlists/diagrams/watchlist-delivery-failure-windows.py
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

NAME = "watchlist-delivery-failure-windows"
ROWS = [  # title, first step, second step, what a restart does, consequence, consequence colour
    ("Send, then record success", ("send", "adapter_out"), ("record success", "application"),
     "nothing recorded: the alert can be sent again", "duplicate delivery", "warning"),
    ("Record success, then send", ("record success", "application"), ("send", "adapter_out"),
     "already recorded: it is never sent", "lost notification", "warning"),
]


def main():
    W = 860
    svg = Svg(W, 440)
    svg.title("Watchlists / optional cooldown", "Two orders, two failure windows")
    svg.text(W / 2, 92, "The process crashes between the two steps, then restarts", 15, INK_SOFT, anchor="middle")
    for r, (title, first, second, after, result, role) in enumerate(ROWS):
        y = 138 + r * 140
        svg.text(28, y, title, 18, TITLE, "bold")
        y += 22
        # step 1 (done)
        f1, b1, t1 = ROLE[first[1]]
        svg.rect(28, y, 150, 50, f1, b1, 1.6, rx=10)
        svg.text(103, y + 31, first[0], 16, t1, "bold", "middle")
        svg.line(182, y + 25, 222, y + 25, LINE, 1.8, arrow=True)
        # crash
        wf, wb, wt = ROLE["warning"]
        svg.add(f'<path d="M248,{y + 4} l10,12 l-6,4 l12,18 l-18,-14 l6,-4 l-10,-10 z" fill="{wb}"/>')
        svg.text(258, y + 66, "crash", 14, wt, "bold", "middle")
        svg.line(276, y + 25, 312, y + 25, LINE_SOFT, 1.8, "5 4", arrow=True)
        # step 2 (never ran)
        f2, b2, t2 = ROLE[second[1]]
        svg.rect(320, y, 150, 50, PAPER, LINE_SOFT, 1.6, rx=10, dash="6 4")
        svg.text(395, y + 24, second[0], 16, INK_SOFT, "bold", "middle")
        svg.text(395, y + 42, "never ran", 12.5, INK_SOFT, anchor="middle", style="italic")
        svg.line(476, y + 25, 512, y + 25, LINE, 1.8, arrow=True)
        # restart
        svg.text(520, y + 20, "after restart:", 14, INK_SOFT, "bold")
        svg.text(520, y + 40, after, 14, INK)
        # result
        svg.rect(520, y + 54, 210, 30, wf, wb, 1.6, rx=15)
        svg.text(625, y + 74, result, 15, wt, "bold", "middle")

    svg.text(W / 2, 422, "An outbox alone does not give exactly-once external delivery: consumers still need idempotency.", 14, INK_SOFT, anchor="middle", style="italic")
    svg.save(Path(__file__).resolve().parent / "Rendered", NAME)


if __name__ == "__main__":
    main()
