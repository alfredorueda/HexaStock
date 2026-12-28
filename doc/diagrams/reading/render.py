"""Render only the optional large-print panels in the sale comparison.

Run with Python 3 and rsvg-convert. Leave the full sequence diagrams intact.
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
    "out": ("#EEE6FC", "#55309A"),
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


if __name__ == "__main__":
    source = HERE / "sale.txt"
    for block in source.read_text(encoding="utf-8").strip().split("\n\n"):
        sequence(*block.splitlines())
