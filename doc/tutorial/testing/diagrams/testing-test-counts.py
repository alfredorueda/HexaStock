#!/usr/bin/env python3
"""Draws testing-test-counts: how HexaStock's tests divide between the fast group and the rest.

Standard library only. Writes Rendered/testing-test-counts.svg and, when rsvg-convert is
installed, Rendered/testing-test-counts.png (copy the PNG to .gitbook/assets/).
Run from anywhere: python3 doc/tutorial/testing/diagrams/testing-test-counts.py
The counts come from target/surefire-reports after ./mvnw verify; update ROWS when they change.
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

NAME = "testing-test-counts"
COUNTED_ON = "December 2026"
ROWS = [  # label, tool, tests (as counted by Surefire), in the fast group?, note on what it starts
    ("Domain", "JUnit", 159, True, ""),
    ("Services and bootstrap", "Mockito", 76, True, ""),
    ("Mappers, market-data adapters", "JUnit, WireMock", 54, True, ""),
    ("Architecture rules", "ArchUnit", 60, True, ""),
    ("REST web slices", "@WebMvcTest", 38, False, "starts Spring MVC, no Docker"),
    ("Database adapters", "Testcontainers", 35, False, "needs Docker"),
    ("Assembled application", "@SpringBootTest", 78, False, "needs Docker"),
]


def main():
    W = 860
    total = sum(r[2] for r in ROWS)
    fast = sum(r[2] for r in ROWS if r[3])
    svg = Svg(W, 520)
    svg.title("Testing / the whole suite", f"{fast} of {total} tests are in the fast group")
    svg.text(W / 2, 92, "Tests per boundary, as counted by Surefire", 15, INK_SOFT, anchor="middle")

    fast_fill, fast_border = "#7CC4C8", ROLE["test"][1]
    slow_fill, slow_border = "#F2B98A", ROLE["adapter_in"][1]
    x0, scale, y = 290, 3.2, 128
    for label, tool, n, is_fast, needs in ROWS:
        if not is_fast and label == "REST web slices":
            y += 16
            svg.line(28, y - 10, W - 28, y - 10, LINE_SOFT, 1, "3 4")
        svg.text(x0 - 16, y + 20, label, 16, INK, "bold", "end")
        svg.text(x0 - 16, y + 38, tool, 13.5, INK_SOFT, anchor="end")
        bw = n * scale
        svg.rect(x0, y + 6, bw, 30, fast_fill if is_fast else slow_fill,
                 fast_border if is_fast else slow_border, 1.4, rx=4)
        svg.text(x0 + bw + 10, y + 27, str(n), 17, TITLE, "bold")
        if needs:
            svg.text(600, y + 27, needs, 14.5, ROLE["adapter_in"][2])
        y += 50

    ly = y + 26
    lx = 150
    svg.rect(lx, ly - 14, 18, 18, fast_fill, fast_border, 1.4, rx=3)
    svg.rich(lx + 26, ly, [("-Dgroups=fast", INK, "bold"), (f"  {fast} tests, about 15 s", INK_SOFT, "normal")], 14.5)
    svg.rect(lx + 330, ly - 14, 18, 18, slow_fill, slow_border, 1.4, rx=3)
    svg.rich(lx + 356, ly, [("outside the fast group", INK, "bold"), (f"  {total - fast} tests", INK_SOFT, "normal")],
             14.5)
    svg.text(W / 2, ly + 34, f"Counted in {COUNTED_ON}. Totals grow as tests are added: "
             "read the current numbers in target/surefire-reports.", 13.5, INK_SOFT, anchor="middle", style="italic")
    svg.h = ly + 52
    svg.save(Path(__file__).resolve().parent / "Rendered", NAME)


if __name__ == "__main__":
    main()
