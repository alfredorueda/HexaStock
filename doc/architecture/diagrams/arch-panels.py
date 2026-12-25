"""Draw the architecture figures that are grids of equal panels.

PlantUML places nested packages well, but it cannot give four panels the same
size and the same top edge. This script draws them as SVG with the HexaStock
colours, using the Python standard library only, then converts each SVG to PNG
with rsvg-convert.

Run from the repository root:

    python3 doc/architecture/diagrams/arch-panels.py

Output:
    Rendered/arch-four-lenses.svg / .png      DDD, Hexagonal, Onion and Clean comparison
    Rendered/arch-history-options.svg / .png  Aggregates, part 3
Copy each PNG to .gitbook/assets/ after checking it.
"""
import os
import subprocess

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "Rendered")

# Colours from doc/diagrams/style/hexastock-style.puml: (fill, border, text)
INK, INK_SOFT, LINE, LINE_SOFT, BRAND = "#1B2B3C", "#3F536A", "#566B84", "#B4C2D0", "#0A7584"
SURFACE = "#F5F8FB"
DOMAIN = ("#DFF3E5", "#2E9A5C", "#155E35")
APP = ("#E1ECFB", "#3A76CF", "#1B4A90")
PORT = ("#F6F9FF", "#3A76CF", "#1B4A90")
IN = ("#FFE8D0", "#E07A12", "#8A4300")
OUT_ROLE = ("#EEE6FC", "#8556D0", "#55309A")
EXT = ("#EDF0F3", "#85929F", "#434F5C")
KEY = ("#FFF6B5", "#A68400", "#665000")
FONT = "Helvetica, Arial, sans-serif"


def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


class Svg:
    def __init__(self, w, h):
        self.w, self.h, self.parts = w, h, []

    def add(self, s):
        self.parts.append(s)

    def rect(self, x, y, w, h, fill, stroke="none", sw=1.5, r=8, dash=None):
        extra = f' stroke-dasharray="{dash}"' if dash else ""
        self.add(f'<rect x="{x:.1f}" y="{y:.1f}" width="{w:.1f}" height="{h:.1f}" rx="{r}" fill="{fill}" '
                 f'stroke="{stroke}" stroke-width="{sw}"{extra}/>')

    def text(self, x, y, s, size=15, color=INK, weight="normal", anchor="start", style="normal"):
        self.add(f'<text x="{x:.1f}" y="{y:.1f}" font-family="{FONT}" font-size="{size}" fill="{color}" '
                 f'font-weight="{weight}" font-style="{style}" text-anchor="{anchor}">{esc(s)}</text>')

    def line(self, x1, y1, x2, y2, color=LINE, sw=2, dash=None, arrow=False):
        extra = f' stroke-dasharray="{dash}"' if dash else ""
        extra += ' marker-end="url(#arrow)"' if arrow else ""
        self.add(f'<line x1="{x1:.1f}" y1="{y1:.1f}" x2="{x2:.1f}" y2="{y2:.1f}" stroke="{color}" '
                 f'stroke-width="{sw}"{extra}/>')

    def title(self, kicker, title):
        self.text(self.w / 2, 36, kicker, size=15, color=BRAND, weight="bold", anchor="middle")
        self.text(self.w / 2, 68, title, size=26, color="#102A43", weight="bold", anchor="middle")

    def save(self, name):
        head = (f'<svg xmlns="http://www.w3.org/2000/svg" width="{self.w}" height="{self.h}" '
                f'viewBox="0 0 {self.w} {self.h}">'
                '<defs><marker id="arrow" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" '
                f'markerHeight="7" orient="auto-start-reverse"><path d="M0,0 L10,5 L0,10 z" fill="{LINE}"/>'
                '</marker></defs>'
                f'<rect width="{self.w}" height="{self.h}" fill="#FFFFFF"/>')
        svg_path = os.path.join(OUT, name + ".svg")
        with open(svg_path, "w", encoding="utf-8") as f:
            f.write(head + "".join(self.parts) + "</svg>\n")
        subprocess.run(["rsvg-convert", "-z", "2", "-o", os.path.join(OUT, name + ".png"), svg_path],
                       check=True)


def grid(svg, top, cols, rows, pw, ph, gap):
    """Top-left corners of equal panels, centered on the canvas."""
    left = (svg.w - (cols * pw + (cols - 1) * gap)) / 2
    return [(left + c * (pw + gap), top + r * (ph + gap)) for r in range(rows) for c in range(cols)]


def box(svg, x, y, w, h, role, title, lines, size=14, dash=None, sw=2):
    """A role-colored box with a bold first line and centered detail lines."""
    svg.rect(x, y, w, h, role[0], role[1], sw=sw, r=10, dash=dash)
    n = 1 + len(lines)
    ty = y + h / 2 - (n - 1) * (size + 4) / 2 + size * 0.35
    svg.text(x + w / 2, ty, title, size=size + 1, weight="bold", anchor="middle")
    for i, ln in enumerate(lines):
        svg.text(x + w / 2, ty + (i + 1) * (size + 4), ln, size=size, color=INK_SOFT, anchor="middle")


# ---------------------------------------------------------------- four lenses
def four_lenses():
    s = Svg(1200, 960)
    s.title("ONE CODEBASE, FOUR LENSES", "DDD, Hexagonal, Onion and Clean read the same sale")
    pw, ph, gap = 560, 390, 28
    lenses = [
        ("DDD", "Which model and language fit the business?", [
            (DOMAIN, "aggregate root: Portfolio", ["cash as Money"], False),
            (DOMAIN, "entity: Holding", ["one per Ticker"], False),
            (DOMAIN, "entity: Lot", ["value objects: Price · ShareQuantity"], True),
        ]),
        ("Hexagonal", "How does the app reach outside technology?", [
            (OUT_ROLE, "adapters", ["PortfolioRestController · JpaPortfolioRepository",
                                    "MongoPortfolioRepository"], False),
            (PORT, "ports", ["PortfolioStockOperationsUseCase · PortfolioPort · TransactionPort"], False),
            (APP, "core", ["PortfolioStockOperationsService", "Portfolio · Holding · Lot"], True),
        ]),
        ("Onion", "How do dependencies protect the domain?", [
            (OUT_ROLE, "infrastructure", ["web, JPA, MongoDB, quote clients"], False),
            (APP, "application services", ["PortfolioStockOperationsService"], False),
            (DOMAIN, "domain model", ["Portfolio · Holding · Lot"], True),
        ]),
        ("Clean", "How do source dependencies protect policy?", [
            (EXT, "frameworks and drivers", ["Spring, MySQL, MongoDB"], False),
            (IN, "interface adapters", ["controller, repositories"], False),
            (APP, "use cases", ["PortfolioStockOperationsService"], False),
            (DOMAIN, "entities", ["Portfolio · Holding · Lot"], True),
        ]),
    ]
    for (px, py), (name, question, rings) in zip(grid(s, 96, 2, 2, pw, ph, gap), lenses):
        s.rect(px, py, pw, ph, SURFACE, LINE_SOFT, sw=1.5, r=16)
        s.text(px + 26, py + 42, name, size=26, weight="bold")
        s.text(px + 26, py + 68, question, size=15, color=INK_SOFT)
        # Every panel's outer ring has the same size; the innermost box fills what is left.
        x, y, w, h = px + 22, py + 88, pw - 44, ph - 88 - 22
        for role, title, lines, inner in rings:
            is_port = role is PORT
            if inner:
                box(s, x, y, w, h, role, title, lines, size=14)
                break
            s.rect(x, y, w, h, "#FFFFFF", role[1], sw=3 if is_port else 2, r=22 if is_port else 12)
            s.text(x + 16, y + 24, title, size=15, color=role[2], weight="bold")
            for i, ln in enumerate(lines):
                s.text(x + 16, y + 44 + i * 18, ln, size=13, color=INK_SOFT)
            band = 34 + 18 * len(lines)
            x, y, w, h = x + 18, y + band, w - 36, h - band - 14
    s.text(s.w / 2, s.h - 22, "Transaction records live outside the Portfolio aggregate. "
           "The four views describe the same code, not four architectures.",
           size=15, color=INK_SOFT, anchor="middle", style="italic")
    s.save("arch-four-lenses")


# ------------------------------------------------------------ history options
def arrow_with_label(s, x1, x2, y, label, color=LINE):
    s.line(x1, y, x2 - 2, y, color=color, sw=2, arrow=True)
    if label:
        s.text((x1 + x2) / 2, y - 10, label, size=13, color=INK_SOFT, anchor="middle")


def history_options():
    s = Svg(1200, 680)
    s.title("AGGREGATE ALTERNATIVES", "Four places to keep the history")
    pw, ph, gap = 560, 270, 28
    panels = grid(s, 96, 2, 2, pw, ph, gap)
    heads = [
        ("A", "history inside the aggregate", None),
        ("B", "separate records, one database transaction", "the baseline on main"),
        ("C", "events and a separate read model", None),
        ("D", "recent window inside, full history outside", None),
    ]
    asks = [
        ["how is growth bounded, and which operations load it?"],
        ["does the service always create both writes?"],
        ["how are duplicates, lag and recovery handled?"],
        ["does the window cover the rule?", "20 operations are not 5 minutes."],
    ]
    for i, ((px, py), (letter, head, tag), ask) in enumerate(zip(panels, heads, asks)):
        baseline = tag is not None
        s.rect(px, py, pw, ph, "#FFFDF0" if baseline else SURFACE, KEY[1] if baseline else LINE_SOFT,
               sw=3 if baseline else 1.5, r=16)
        s.add(f'<text x="{px + 26}" y="{py + 40}" font-family="{FONT}" font-size="20" fill="{INK}">'
              f'<tspan font-weight="bold">{letter}</tspan> · {esc(head)}</text>')
        if tag:
            s.text(px + 26, py + 64, tag, size=14, color=BRAND, weight="bold")
        # Body: boxes in one row, centered in the panel.
        by, bh = py + 78, 92
        cx = px + pw / 2
        if letter == "A":
            box(s, cx - 130, by, 260, bh, DOMAIN, "Portfolio", ["holdings, lots", "+ every transaction"])
        elif letter == "B":
            box(s, px + 40, by, 170, bh, DOMAIN, "Portfolio", ["holdings, lots"])
            box(s, px + pw - 210, by, 170, bh, DOMAIN, "Transaction", ["records"])
            s.line(px + 212, by + bh / 2, px + pw - 212, by + bh / 2, color=BRAND, sw=4)
            s.text(cx, by + bh / 2 - 12, "one commit", size=15, color=BRAND, weight="bold", anchor="middle")
        elif letter == "C":
            w3, g3 = 130, 56
            x0 = cx - (3 * w3 + 2 * g3) / 2
            box(s, x0, by, w3, bh, DOMAIN, "Portfolio", ["+ outbox", "message"], size=13)
            box(s, x0 + w3 + g3, by, w3, bh, OUT_ROLE, "relay", ["publishes,", "maybe twice"], size=13)
            box(s, x0 + 2 * (w3 + g3), by, w3, bh, APP, "read model", ["built later"], size=13)
            arrow_with_label(s, x0 + w3 + 2, x0 + w3 + g3, by + bh / 2, "")
            arrow_with_label(s, x0 + 2 * w3 + g3 + 2, x0 + 2 * (w3 + g3), by + bh / 2, "may lag")
        else:
            box(s, px + 40, by, 175, bh, DOMAIN, "Portfolio", ["+ last N operations"])
            box(s, px + pw - 215, by, 175, bh, DOMAIN, "full history", ["outside"])
            s.line(px + 222, by + bh / 2, px + pw - 222, by + bh / 2, color=LINE, sw=2, dash="7,5")
            s.text(cx, by + bh / 2 - 12, "kept consistent", size=13, color=INK_SOFT, anchor="middle")
        # The question sits right under the boxes, in every panel at the same height.
        ay = by + bh + 42
        s.line(px + 26, ay - 24, px + pw - 26, ay - 24, color=LINE_SOFT, sw=1)
        s.add(f'<text x="{px + 26}" y="{ay}" font-family="{FONT}" font-size="15" fill="{INK}">'
              f'<tspan font-weight="bold">Ask:</tspan> {esc(ask[0])}</text>')
        for j, ln in enumerate(ask[1:]):
            s.text(px + 26 + 38, ay + 21 * (j + 1), ln, size=15)
    s.save("arch-history-options")


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    four_lenses()
    history_options()
