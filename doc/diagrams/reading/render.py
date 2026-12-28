"""Generate the book-column figures from the lessons in this directory.

Run with Python 3 and rsvg-convert. Original detail diagrams stay independent.
Each lesson uses a title, then one row per step or alternative. A | separates
a heading from its explanation, a / within a heading starts another line.
"""
from html import escape
from pathlib import Path
import shutil
import subprocess

HERE = Path(__file__).resolve().parent
ASSETS = HERE.parents[2] / ".gitbook/assets"
OUT = HERE / "Rendered"
INK, TEAL, MUTED = "#102A43", "#086F7D", "#3F536A"
# Fill and label colours follow hexastock-style.puml.
PALETTE = {
    "domain": ("#DFF3E5", "#155E35"),
    "app": ("#E1ECFB", "#1B4A90"),
    "in": ("#FFE8D0", "#8A4300"),
    "out": ("#EEE6FC", "#55309A"),
    "test": ("#D8F1F2", "#0A5F64"),
    "error": ("#FCE4DE", "#9E2C1B"),
    "key": ("#FFF6B5", "#665000"),
    "ext": ("#E9F0F7", "#30465C"),
    "port": ("#F6F9FF", "#1B4A90"),
}


class Figure:
    def __init__(self, name, topic, title):
        self.name = name
        self.nodes = [f'<title>{escape(topic)} · {escape(title)}</title>']
        self.text(18, 27, topic.upper(), 17, TEAL, True)
        self.text(18, 61, title, 26, INK, True)
        self.line(18, 77, 622, 77, "#B4C2D0")

    def box(self, x, y, w, h, fill, radius=8):
        self.nodes.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radius}" fill="{fill}"/>')

    def line(self, x, y, end, bottom, color=TEAL, dash=False):
        pattern = ' stroke-dasharray="6 5"' if dash else ""
        self.nodes.append(f'<path d="M{x} {y} L{end} {bottom}" stroke="{color}" stroke-width="2"{pattern}/>')

    def arrow(self, x, y, end, dash=False):
        c = MUTED if dash else TEAL
        d = 11 if x < end else -11
        self.line(x, y, end - d, y, c, dash)
        self.nodes.append(f'<path d="M{end} {y} l{-d} -6 v12 Z" fill="{c}"/>')

    def text(self, x, y, label, size=19, color=INK, bold=False, center=False):
        align = "middle" if center else "start"
        weight = "bold" if bold else "normal"
        self.nodes.append(f'<text x="{x}" y="{y}" font-size="{size}" fill="{color}" '
                          f'font-weight="{weight}" text-anchor="{align}">{escape(label)}</text>')

    def lines(self, x, mid, labels, color, bold=False, center=False):
        for i, label in enumerate(labels):
            self.text(x, mid + 7 + 24*i - 12*(len(labels)-1), label, 19, color, bold, center)

    def save(self, height):
        assert height <= 790, (self.name, height)
        OUT.mkdir(exist_ok=True)
        svg = OUT / (self.name + ".svg")
        png = OUT / (self.name + ".png")
        body = "\n".join(self.nodes)
        svg.write_text(f'<svg xmlns="http://www.w3.org/2000/svg" width="640" height="{height}" '
                       f'viewBox="0 0 640 {height}" font-family="Arial, Helvetica, sans-serif">\n'
                       f'<rect width="640" height="{height}" fill="white"/>\n{body}\n</svg>\n', encoding="utf-8")
        subprocess.run(["rsvg-convert", "-z", "3", "-o", png, svg], check=True)
        shutil.copyfile(png, ASSETS / ("read-" + png.name))


def lesson(header, *rows):
    name, kind, topic, title = header.split("|")
    f = Figure(name, topic, title)
    y = 93
    for i, row in enumerate(rows):
        if row.startswith("="):
            f.text(18, y + 22, row[1:], 18, TEAL, True)
            y += 38
            continue
        role, label, *lines = row.split("|")
        bg, ink = PALETTE[role]
        labels = label.split("/")
        h = max(len(labels), len(lines))*24 + 24
        mid = y + h//2
        if kind == "flow":
            if i:
                f.line(34, y - 10, 34, mid, "#83A8B1")
            if i < len(rows)-1:
                f.line(34, mid, 34, y + h, "#83A8B1")
            f.box(17, mid-17, 34, 34, TEAL, 17)
            f.text(34, mid+7, str(i+1), 19, "white", True, True)
        x = 64 if kind == "flow" else 18
        f.box(x, y, 622-x, h, "#F3F7FA")
        f.box(x, y, 176, h, bg)
        f.lines(x+88, mid, labels, ink, True, True)
        f.lines(x+192, mid, lines, INK)
        y += h + 10
    f.save(y+6)


def sequence(header, *rows):
    name, _, topic, title = header.split("|")
    f = Figure(name, topic, title)
    for x, actor in zip((95, 545), rows[0].split("|")):
        role, text = actor.split(" ", 1)
        bg, ink = PALETTE[role]
        f.box(x-78, 93, 156, 66, bg)
        f.lines(x, 126, text.split("/"), ink, True, True)
    y = 159
    for row in rows[1:]:
        if row.startswith("="):
            f.box(18, y+10, 604, 42, "#E4F3F3")
            f.text(320, y+38, row[1:], 19, TEAL, True, True)
            y += 62
            continue
        lines = row[1:].split("|")
        h = len(lines)*24+32
        for x in (95, 545):
            f.line(x, y, x, y+h, "#A9BDCB", True)
        f.lines(320, y+h//2-4, lines, INK, center=True)
        if row.startswith(">"):
            f.arrow(95, y+h-9, 545)
        else:
            assert row.startswith("<")
            f.arrow(545, y+h-9, 95, True)
        y += h
    f.save(y+12)


def stages():
    labels = ["Specify", "Domain test", "FIFO", "HTTP", "Service",
              "Persistence", "Consistency", "Errors", "Verify"]
    for n, label in enumerate(labels, 1):
        f = Figure(f"sell-path-{n}", f"Sell stock   /   Stage {n} of 9", label)
        f.line(40, 112, 600, 112, "#ABC2CB")
        for j in range(1, 10):
            x = 40 + (j-1)*70
            f.box(x-19, 93, 38, 38, TEAL if n == j else "#E9F0F7", 19)
            f.text(x, 119, str(j), 20, "white" if n == j else MUTED, True, True)
        f.save(143)



def charts():
    f = Figure("watchlist-threshold-matches", "Lab 3   /   AAPL alerts", "Price at or below the threshold")
    for x, label in zip((92, 250, 399, 548), ("Price", "Limit 130", "Limit 140", "Limit 150")):
        f.text(x, 115, label, 19, MUTED, True, True)
    for y, price in [(132, 145), (206, 128)]:
        f.text(92, y+38, str(price), 23, INK, True, True)
        for x, threshold in zip((250, 399, 548), (130, 140, 150)):
            ok = price <= threshold
            bg, ink = PALETTE["domain" if ok else "ext"]
            f.box(x-66, y, 132, 60, bg)
            f.text(x, y+37, "Match" if ok else "Skip", 20, ink, True, True)
    f.text(18, 306, "At 140, both the 140 and the 150 alerts would match.")
    f.save(326)

    f = Figure("watchlist-missed-between-polls", "Lab 3   /   Sampling", "A dip between polls goes unseen")
    for price in (135, 140, 145, 150):
        y = 110 + 12*(150-price)
        f.text(22, y+6, str(price))
        f.line(72, y, 600, y, TEAL if price == 140 else "#C7D3DE", True)
    points = [(80, 145), (250, 147), (310, 144), (335, 136), (366, 142), (420, 143), (590, 145)]
    for (x, p), (x2, p2) in zip(points, points[1:]):
        f.line(x, 110+12*(150-p), x2, 110+12*(150-p2), "#325DA1")
    for i, (x, p) in enumerate([points[j] for j in (0, 1, 5, 6)], 1):
        f.box(x-6, 104+12*(150-p), 12, 12, "#1B4A90", 6)
        f.text(x, 96+12*(150-p), str(p), 19, INK, True, True)
        f.text(x, 326, f"Poll {i}", 19, MUTED, True, True)
    f.text(84, 220, "Threshold 140", 19, TEAL, True)
    f.text(18, 372, "All four observed quotes exceed 140. No alert fires.")
    f.save(390)

    f = Figure("lot-selection-policies", "Lab 2   /   Sell 12 shares at 150", "Which lots supply the 12 shares?")
    f.text(18, 111, "Oldest to newest      10 at 100      ·      8 at 130      ·      5 at 110")
    for i, (name, counts, cost) in enumerate([("FIFO", (10, 2, 0), 1260), ("LIFO", (0, 7, 5), 1460),
                                               ("HIFO", (0, 8, 4), 1480)]):
        y = 146 + i*92
        f.text(18, y+20, name, 20, INK, True)
        x = 119
        for n, take in zip((10, 8, 5), counts):
            for j in range(n):
                f.box(x, y, 16, 23, TEAL if j < take else "#D9E3EB", 3)
                x += 20
            x += 16
        f.text(119, y+53, f"Cost {cost}      ·      Profit {1800-cost}      ·      Proceeds 1800")
    f.box(18, 425, 18, 23, TEAL, 3)
    f.text(46, 444, "Sold (12)")
    f.box(205, 425, 18, 23, "#D9E3EB", 3)
    f.text(233, 444, "Kept (11)")
    f.save(469)


def architecture():
    f = Figure("hexastock-at-a-glance", "HexaStock   /   Runtime", "Three features behind the HTTP API")
    for x, label in [(98, "REST input"), (320, "Feature core"), (542, "Output")]:
        f.text(x, 115, label, 19, MUTED, True, True)
    for i, (web, name, model, adapter, destination) in enumerate([
        ("Sign in", "Identity", "User, session", "JPA or MongoDB", "Storage"),
        ("Buy and sell", "Portfolio", "Holding, lot", "JPA or MongoDB", "Storage"),
        ("Get a quote", "Market data", "Stock price", "Price provider", "API or demo"),
    ]):
        y = 189 + i*121
        f.box(18, y-35, 160, 70, PALETTE["in"][0])
        f.text(98, y+7, web, 19, PALETTE["in"][1], True, True)
        f.arrow(179, y, 211)
        f.nodes.append(f'<path d="M212 {y} l28 -54 h160 l28 54 -28 54 h-160 Z" '
                       'fill="#DFF3E5" stroke="#2E9A5C" stroke-width="2"/>')
        f.text(320, y-5, name, 20, "#155E35", True, True)
        f.text(320, y+20, model, 18, INK, center=True)
        f.arrow(429, y, 461)
        f.box(462, y-35, 160, 70, PALETTE["out"][0])
        f.text(542, y-5, adapter, 18, "#55309A", True, True)
        f.text(542, y+20, destination, 18, INK, center=True)
    f.text(18, 524, "Portfolio also uses the public price port from market data.")
    f.text(18, 554, "Storage profiles select MySQL via JPA or MongoDB.")
    f.save(575)


def paths(header, *rows):
    """Three nodes per path. Dashed arrows point towards imported types."""
    name, _, topic, title = header.split("|")
    f = Figure(name, topic, title)
    y = 90
    for row in rows:
        if row.startswith("="):
            f.text(18, y+22, row[1:], 18, TEAL, True)
            y += 42
            continue
        arrows, *parts = row.split("|")
        assert len(parts) == 3 and len(arrows) == 2
        for x, part in zip((18, 233, 448), parts):
            role, labels = part.split(" ", 1)
            bg, ink = PALETTE[role]
            f.box(x, y, 174, 76, bg)
            f.lines(x+87, y+38, labels.split("/"), ink, True, True)
        for x, direction in zip((195, 410), arrows):
            start, end = (x+35, x) if direction == "<" else (x, x+35)
            f.arrow(start, y+38, end, direction != "+")
        y += 97
    f.save(y)


if __name__ == "__main__":
    architecture()
    charts()
    stages()
    for source in sorted(HERE.glob("*.txt")):
        for block in source.read_text(encoding="utf-8").strip().split("\n\n"):
            header, *rows = block.splitlines()
            draw = {"sequence": sequence, "flow": lesson, "map": lesson, "paths": paths}
            draw[header.split("|")[1]](header, *rows)
