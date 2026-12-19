#!/usr/bin/env python3
"""Draws lot-selection-policies: the shared FIFO / LIFO / HIFO example of Lab 2, lot selection policies.

Standard library only. Writes Rendered/lot-selection-policies.svg and, when rsvg-convert is
installed, Rendered/lot-selection-policies.png (copy the PNG to .gitbook/assets/).
Run from anywhere: python3 doc/labs/lab-2-lot-selection/diagrams/lot-selection-policies.py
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

NAME = "lot-selection-policies"
LOTS = [("Oldest", 10, 100), ("Middle", 8, 130), ("Newest", 5, 110)]  # chronological order
SELL, PRICE = 12, 150
POLICIES = [  # name, rule, order in which lots are used (indexes into LOTS)
    ("FIFO", "oldest first", [0, 1, 2]),
    ("LIFO", "newest first", [2, 1, 0]),
    ("HIFO", "highest price first", [1, 2, 0]),
]


def consume(order):
    left, taken = SELL, [0, 0, 0]
    for i in order:
        take = min(left, LOTS[i][1])
        taken[i], left = take, left - take
    return taken


def main():
    W, U, GAP, X0 = 860, 19, 16, 200
    svg = Svg(W, 448)
    svg.title("Lot selection / shared example", "Same lots, three policies, three cost bases")
    svg.text(W / 2, 92, f"Sell {SELL} shares at ${PRICE} from three lots bought at different times",
             15, INK_SOFT, anchor="middle")

    # column headers: one per lot
    x = X0
    lot_x = []
    for name, qty, price in LOTS:
        lot_x.append(x)
        svg.text(x + qty * U / 2, 132, f"{name}", 14, INK_SOFT, "bold", "middle")
        svg.text(x + qty * U / 2, 150, f"{qty} @ ${price}", 15, INK, anchor="middle")
        x += qty * U + GAP
    svg.text(760, 141, "cost basis", 14, INK_SOFT, "bold", "middle")

    sold_f, sold_b, sold_t = ROLE["highlight"]
    keep_f, keep_b, keep_t = ROLE["domain"]
    for r, (pname, rule, order) in enumerate(POLICIES):
        y = 172 + r * 82
        taken = consume(order)
        svg.text(28, y + 22, pname, 20, TITLE, "bold")
        svg.text(28, y + 42, rule, 14, INK_SOFT)
        for i, (name, qty, price) in enumerate(LOTS):
            x0 = lot_x[i]
            # one bar per lot part (sold, still owned), with a faint tick per share
            for start, count, fill, border in ((0, taken[i], sold_f, sold_b),
                                               (taken[i], qty - taken[i], keep_f, keep_b)):
                if count:
                    svg.rect(x0 + start * U + 1, y + 6, count * U - 2, 34, fill, border, 1.4, rx=5)
                    for s in range(1, count):
                        tx = x0 + (start + s) * U
                        svg.add(f'<line x1="{tx:.1f}" y1="{y + 12}" x2="{tx:.1f}" y2="{y + 34}" '
                                f'stroke="{border}" stroke-opacity="0.35" stroke-width="1"/>')
            if taken[i]:
                rank = order.index(i) + 1
                cx = x0 + taken[i] * U / 2
                svg.add(f'<circle cx="{cx:.1f}" cy="{y - 6:.1f}" r="9" fill="{BRAND}"/>')
                svg.text(cx, y - 1.5, str(rank), 12, PAPER, "bold", "middle")
                svg.text(cx, y + 29, str(taken[i]), 16, sold_t, "bold", "middle", halo=sold_f)
            left = qty - taken[i]
            if left:
                svg.text(x0 + (taken[i] + left / 2) * U, y + 29, str(left), 16, keep_t, "bold", "middle", halo=keep_f)
        cost = sum(t * LOTS[i][2] for i, t in enumerate(taken))
        svg.text(760, y + 25, f"${cost:,}", 22, TITLE, "bold", "middle")
        svg.text(760, y + 44, f"profit ${SELL * PRICE - cost:,}", 14, INK_SOFT, anchor="middle")

    # legend and the shared result
    ly = 418
    svg.rect(28, ly - 13, 16, 16, sold_f, sold_b, 1.2, rx=3)
    svg.text(52, ly, "sold", 14, INK)
    svg.rect(100, ly - 13, 16, 16, keep_f, keep_b, 1.2, rx=3)
    svg.text(124, ly, "still owned", 14, INK)
    svg.add(f'<circle cx="222" cy="{ly - 5}" r="9" fill="{BRAND}"/>')
    svg.text(222, ly - 0.5, "1", 12, PAPER, "bold", "middle")
    svg.text(238, ly, "order of use", 14, INK)
    svg.rect(372, ly - 22, 460, 32, ROLE["feature"][0], ROLE["feature"][1], 1.2, rx=16)
    svg.rich(602, ly, [("All three: ", INK, "bold"),
                       (f"proceeds {SELL} × ${PRICE} = ${SELL * PRICE:,} · 11 shares left", INK, "normal")],
             15, "middle")
    svg.save(Path(__file__).resolve().parent / "Rendered", NAME)


if __name__ == "__main__":
    main()
