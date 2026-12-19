"""Draw the Sell Stock charts that show quantities: shares, lots and money.

PlantUML draws boxes and arrows well, but not "12 squares, 10 of them sold".
This script writes those figures as SVG with the HexaStock colours, using the
Python standard library only, then converts each SVG to PNG with rsvg-convert.

Run from the repository root:

    python3 doc/tutorial/sellStocks/diagrams/sell-charts.py

Output (next to the PlantUML renders):
    Rendered/sell-alice-sale.svg / .png        Stage 1, Ubiquitous Language
    Rendered/sell-fifo-lot-by-lot.svg / .png   Stage 3
    Rendered/sell-max-sale-rule.svg / .png     Maximum sale percentage (extra exercise), Domain-only path
    Rendered/sell-two-sellers.svg / .png       Stage 7
    Rendered/sell-test-scope.svg / .png        Stage 9
Copy each PNG to .gitbook/assets/ after checking it.
"""
import os
import subprocess

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "Rendered")

# Colours from doc/diagrams/style/hexastock-style.puml
INK, INK_SOFT, LINE, LINE_SOFT, BRAND = "#1B2B3C", "#3F536A", "#566B84", "#B4C2D0", "#0A7584"
SURFACE = "#F5F8FB"
DOMAIN = ("#DFF3E5", "#2E9A5C", "#155E35")
APP = ("#E1ECFB", "#3A76CF", "#1B4A90")
EXT = ("#EDF0F3", "#85929F", "#434F5C")
WARN = ("#FCE4DE", "#DA5741", "#9E2C1B")
KEY = ("#FFF6B5", "#A68400", "#665000")
OK_COLOR, ERR_COLOR = "#23884F", "#C8372D"
FONT = "Helvetica, Arial, sans-serif"


def esc(s):
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


class Svg:
    def __init__(self, w, h):
        self.w, self.h, self.parts = w, h, []

    def add(self, s):
        self.parts.append(s)

    def rect(self, x, y, w, h, fill, stroke="none", sw=1.5, r=6, dash=None, opacity=None):
        extra = f' stroke-dasharray="{dash}"' if dash else ""
        extra += f' fill-opacity="{opacity}"' if opacity is not None else ""
        self.add(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}" '
                 f'stroke="{stroke}" stroke-width="{sw}"{extra}/>')

    def text(self, x, y, s, size=17, color=INK, weight="normal", anchor="start", style="normal"):
        self.add(f'<text x="{x}" y="{y}" font-family="{FONT}" font-size="{size}" fill="{color}" '
                 f'font-weight="{weight}" font-style="{style}" text-anchor="{anchor}">{esc(s)}</text>')

    def line(self, x1, y1, x2, y2, color=LINE, sw=2, dash=None, arrow=False):
        extra = f' stroke-dasharray="{dash}"' if dash else ""
        extra += ' marker-end="url(#arrow)"' if arrow else ""
        self.add(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{color}" '
                 f'stroke-width="{sw}"{extra}/>')

    def poly(self, points, fill, stroke="none", sw=1.5, opacity=None):
        pts = " ".join(f"{x:.1f},{y:.1f}" for x, y in points)
        extra = f' fill-opacity="{opacity}"' if opacity is not None else ""
        self.add(f'<polygon points="{pts}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"{extra}/>')

    def circle(self, x, y, r, fill, stroke, sw=2):
        self.add(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}"/>')

    def title(self, kicker, title):
        self.text(self.w / 2, 34, kicker, size=15, color=BRAND, weight="bold", anchor="middle")
        self.text(self.w / 2, 66, title, size=26, color="#102A43", weight="bold", anchor="middle")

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


def shares(svg, x, y, sold, kept, size=26, gap=6, removed=False):
    """A row of share squares: sold ones in yellow, kept ones in green."""
    for i in range(sold + kept):
        xi = x + i * (size + gap)
        if removed:
            svg.rect(xi, y, size, size, "#FFFFFF", LINE_SOFT, sw=1.5, r=4, dash="4,3")
        elif i < sold:
            svg.rect(xi, y, size, size, KEY[0], KEY[1], sw=2, r=4)
        else:
            svg.rect(xi, y, size, size, DOMAIN[0], DOMAIN[1], sw=2, r=4)
    return x + (sold + kept) * (size + gap) - gap


def chip(svg, x, y, label, colours, size=16, w=None, anchor="start"):
    w = w or (len(label) * size * 0.56 + 20)
    x0 = x - w / 2 if anchor == "middle" else x
    svg.rect(x0, y, w, size + 14, colours[0], colours[1], sw=1.5, r=(size + 14) / 2)
    svg.text(x0 + w / 2, y + size + 2, label, size=size, color=colours[2], weight="bold", anchor="middle")
    return w


def alice_sale():
    s = Svg(1000, 470)
    s.title("01 / SPECIFY", "Sell 12 at 150.00: FIFO takes the oldest shares first")

    # Left: the holding before the sale.
    s.rect(20, 95, 520, 350, SURFACE, "#CFDAE5", sw=1.2, r=14)
    s.text(42, 128, "AAPL HOLDING BEFORE THE SALE", size=15, color=INK_SOFT, weight="bold")
    s.text(42, 172, "Lot 1 · oldest", size=18, weight="bold")
    s.text(42, 196, "10 bought at 100.00", size=16, color=INK_SOFT)
    shares(s, 220, 160, 10, 0, size=24, gap=6)
    s.text(220, 222, "take all 10, then remove the empty lot", size=15, color=KEY[2])
    s.text(42, 272, "Lot 2 · newest", size=18, weight="bold")
    s.text(42, 296, "5 bought at 120.00", size=16, color=INK_SOFT)
    shares(s, 220, 260, 2, 3, size=24, gap=6)
    s.text(220, 322, "take 2, keep 3", size=15, color=KEY[2])
    # Legend
    s.rect(42, 372, 20, 20, KEY[0], KEY[1], sw=2, r=4)
    s.text(70, 388, "sold: 12 shares", size=16)
    s.rect(230, 372, 20, 20, DOMAIN[0], DOMAIN[1], sw=2, r=4)
    s.text(258, 388, "kept: 3 shares", size=16)
    s.text(42, 425, "Each square is one share.", size=15, color=INK_SOFT, style="italic")

    s.line(548, 270, 578, 270, arrow=True)

    # Right: the money.
    x0, unit = 600, 360 / 1800.0
    s.rect(586, 95, 394, 350, SURFACE, "#CFDAE5", sw=1.2, r=14)
    s.text(608, 128, "THE MONEY", size=15, color=INK_SOFT, weight="bold")
    s.text(608, 166, "Proceeds = 12 × 150.00", size=17, weight="bold")
    s.rect(x0 + 8, 178, 1800 * unit, 40, APP[0], APP[1], sw=2, r=6)
    s.text(x0 + 8 + 1800 * unit / 2, 205, "1800.00", size=18, color=APP[2], weight="bold", anchor="middle")
    s.text(608, 256, "= cost basis + profit", size=17, weight="bold")
    s.rect(x0 + 8, 268, 1240 * unit, 40, EXT[0], EXT[1], sw=2, r=6)
    s.text(x0 + 8 + 1240 * unit / 2, 295, "1240.00", size=18, color=EXT[2], weight="bold", anchor="middle")
    s.rect(x0 + 8 + 1240 * unit, 268, 560 * unit, 40, DOMAIN[0], DOMAIN[1], sw=2, r=6)
    s.text(x0 + 8 + 1240 * unit + 560 * unit / 2, 295, "560.00", size=18, color=DOMAIN[2], weight="bold",
           anchor="middle")
    s.text(608, 332, "10 × 100.00 + 2 × 120.00", size=15, color=EXT[2])
    s.text(x0 + 8 + 1240 * unit + 560 * unit / 2, 332, "profit", size=15, color=DOMAIN[2], anchor="middle")
    s.rect(608, 360, 350, 64, KEY[0], KEY[1], sw=2, r=10)
    s.text(783, 388, "Cash grows by the proceeds,", size=17, color=INK, weight="bold", anchor="middle")
    s.text(783, 412, "+ 1800.00, not by the profit", size=17, color=INK, weight="bold", anchor="middle")
    s.save("sell-alice-sale")


def fifo_lot_by_lot():
    s = Svg(1000, 535)
    s.title("03 / DOMAIN", "FIFO, lot by lot: the oldest shares go first")
    # Legend
    lx = 330
    for colours, label, dash in [((KEY[0], KEY[1]), "taken by the sale", None),
                                 ((DOMAIN[0], DOMAIN[1]), "kept", None),
                                 (("#FFFFFF", LINE_SOFT), "removed lot", "4,3")]:
        s.rect(lx, 88, 18, 18, colours[0], colours[1], sw=2, r=4, dash=dash)
        s.text(lx + 26, 103, label, size=15, color=INK_SOFT)
        lx += 26 + len(label) * 8.2 + 30
    panels = [
        ("BEFORE THE LOOP", "Check 15 ≥ 12 first:", "no lot changes yet", [(0, 10, False), (0, 5, False)],
         [("to sell: 12", EXT)]),
        ("ITERATION 1 · LOT 1", "take min(10, 12) = 10", "Lot 1 is empty: removed", [(10, 0, False), (0, 5, False)],
         [("cost +1000.00", APP), ("to sell: 2", EXT)]),
        ("ITERATION 2 · LOT 2", "take min(5, 2) = 2", "3 shares stay in Lot 2", [(0, 10, True), (2, 3, False)],
         [("cost +240.00", APP), ("to sell: 0", EXT)]),
    ]
    pw, gap, top = 300, 30, 125
    for i, (head, l1, l2, lots, chips) in enumerate(panels):
        x = 20 + i * (pw + gap)
        s.rect(x, top, pw, 290, SURFACE, "#CFDAE5", sw=1.2, r=14)
        s.text(x + 18, top + 32, head, size=15, color=INK_SOFT, weight="bold")
        for j, (sold, kept, removed) in enumerate(lots):
            y = top + 62 + j * 62
            name = "Lot 1 · 100.00" if j == 0 else "Lot 2 · 120.00"
            colour = LINE_SOFT if removed else INK_SOFT
            s.text(x + 18, y + 2, name + ("  (removed)" if removed else ""), size=15, color=colour)
            shares(s, x + 18, y + 12, sold, kept, size=20, gap=6, removed=removed)
        s.text(x + 18, top + 202, l1, size=17, weight="bold")
        s.text(x + 18, top + 226, l2, size=16, color=INK_SOFT)
        cx = x + 18
        for label, colours in chips:
            cx += chip(s, cx, top + 244, label, colours, size=15) + 10
        if i < 2:
            s.line(x + pw + 4, top + 145, x + pw + gap - 4, top + 145, arrow=True)
    # Result strip
    s.rect(20, 450, 960, 66, KEY[0], KEY[1], sw=2, r=12)
    s.text(500, 477, "Result (US-07.FIFO-2): cost basis 1000.00 + 240.00 = 1240.00", size=18, weight="bold",
           anchor="middle")
    s.text(500, 503, "proceeds 12 × 150.00 = 1800.00 · profit 560.00 · Lot 2 keeps 3 shares", size=17,
           anchor="middle")
    s.save("sell-fifo-lot-by-lot")


def two_sellers():
    """Stage 7: two requests both try to sell the same 10 shares (illustrative timing)."""
    s = Svg(1000, 668)
    s.title("07 / CONSISTENCY", "Two sellers, 10 shares: one sale wins, the other gets 409")
    OUTP = ("#EEE6FC", "#8556D0", "#55309A")
    FEAT = ("#E9F0F7", "#4F6F8F", "#30465C")
    OKC = ("#FFFFFF", OK_COLOR, OK_COLOR)

    def block(x, y, w, label, colours, dash=None, bold=False):
        s.rect(x, y, w, 36, colours[0], colours[1], sw=2, r=8, dash=dash)
        s.text(x + w / 2, y + 24, label, size=15, color=colours[2], weight="bold" if bold else "normal",
               anchor="middle")

    def panel(top, heading, note, lanes, marker_x, retry=None):
        h = 240 if retry else 200
        s.rect(20, top, 960, h, SURFACE, "#CFDAE5", sw=1.2, r=14)
        s.text(40, top + 30, heading, size=16, color=INK, weight="bold")
        s.text(40, top + h - 14, note, size=15, color=INK_SOFT, style="italic")
        s.line(marker_x, top + 44, marker_x, top + 162, color=LINE_SOFT, sw=2, dash="5,4")
        for i, (name, blocks) in enumerate(lanes):
            y = top + 56 + i * 54
            s.text(40, y + 24, name, size=15, color=INK_SOFT, weight="bold")
            for x, w, label, colours, *rest in blocks:
                block(x, y, w, label, colours, dash=rest[0] if rest else None,
                      bold=colours in (WARN, KEY, OKC))
        if retry:
            x1, x2, y = retry
            s.line(x1, y, x2, y, color=WARN[1], sw=2)
            s.line(x1, y - 6, x1, y + 6, color=WARN[1], sw=2)
            s.line(x2, y - 6, x2, y + 6, color=WARN[1], sw=2)
            s.text((x1 + x2) / 2, y + 24, "retry: the whole use case, new transaction", size=14, color=WARN[2],
                   weight="bold", anchor="middle")

    wait = (EXT[0], EXT[1], EXT[2])
    panel(92, "JPA (MySQL): a row lock makes B wait",
          "B loads only after A commits, so the domain rule sees 0 shares left.",
          [("Request A", [(160, 160, "lock + load: 10", OUTP), (324, 74, "quote", FEAT),
                          (402, 84, "sell 10", DOMAIN), (490, 150, "save + commit", KEY),
                          (648, 84, "200 OK", OKC)]),
           ("Request B", [(160, 480, "waits for the row lock", wait, "6,4"), (648, 100, "load: 0", OUTP),
                          (752, 74, "quote", FEAT), (830, 140, "rejected: 409", WARN)])],
          644)
    panel(318, "MongoDB: a version check makes B retry",
          "B's save uses stale version v1 and fails; the retry reloads and sees 0 shares left.",
          [("Request A", [(160, 160, "load v1: 10", OUTP), (324, 74, "quote", FEAT),
                          (402, 84, "sell 10", DOMAIN), (490, 150, "save v2 + commit", KEY),
                          (648, 84, "200 OK", OKC)]),
           ("Request B", [(160, 160, "load v1: 10", OUTP), (324, 74, "quote", FEAT),
                          (402, 84, "sell 10", DOMAIN), (490, 150, "stale save fails", WARN),
                          (648, 100, "load v2: 0", OUTP), (752, 74, "quote", FEAT), (830, 140, "rejected: 409", WARN)])],
          644, retry=(648, 970, 484))
    # Legend
    lx, ly = 40, 584
    items = [(OUTP, "load or save (persistence)"), (FEAT, "price from marketdata"), (DOMAIN, "domain rule"),
             (KEY, "commit"), (WARN, "rejected or failed")]
    for colours, label in items:
        s.rect(lx, ly, 20, 20, colours[0], colours[1], sw=2, r=4)
        s.text(lx + 28, ly + 16, label, size=15, color=INK_SOFT)
        lx += 28 + len(label) * 7.9 + 26
    s.text(40, 640, "Illustrative order of steps, not to time scale. The dashed line marks A's commit.", size=15,
           color=INK_SOFT, style="italic")
    s.save("sell-two-sellers")


def test_scope():
    """Stage 9: which parts of the sale each existing test class exercises."""
    s = Svg(1000, 640)
    s.title("09 / VERIFICATION", "Which part of the sale does each test exercise?")
    IN = ("#FFE8D0", "#E07A12", "#8A4300")
    OUTP = ("#EEE6FC", "#8556D0", "#55309A")
    TEST = ("#D8F1F2", "#11939A", "#0A5F64")
    cols = [("HTTP", "adapter", IN), ("Service", "", APP), ("Domain", "", DOMAIN),
            ("Persistence", "adapter", OUTP), ("MySQL or", "MongoDB", EXT)]
    gx, cw, top = 390, 118, 96
    for i, (a, b, colours) in enumerate(cols):
        x = gx + i * cw
        s.rect(x + 3, top, cw - 6, 52, colours[0], colours[1], sw=2, r=8)
        s.text(x + cw / 2, top + (22 if b else 32), a, size=15, color=INK, weight="bold", anchor="middle")
        if b:
            s.text(x + cw / 2, top + 42, b, size=14, color=colours[2], anchor="middle")
        s.line(x + cw / 2, top + 56, x + cw / 2, 560, color="#E3EAF1", sw=2)
    rows = [
        (["HoldingTest"], "fast", 2, 2, "FIFO cost, remaining lots", None),
        (["PortfolioTest"], "fast", 2, 2, "cash and lots change together", None),
        (["PortfolioStockOperationsServiceTest"], "fast · ports are doubles", 1, 2, "orchestration", None),
        (["PortfolioRestControllerTest"], "no database · use cases mocked", 0, 0, "HTTP mapping", None),
        (["JpaPortfolioRepositoryContractTest", "MongoPortfolioRepositoryContractTest"], "Docker", 3, 4,
         "port on real storage", None),
        (["PortfolioTradingRestIntegrationTest"], "Docker · fixed test prices", 0, 4,
         "HTTP, wiring, domain and MySQL round trips", None),
        (["HexagonalArchitectureTest", "FeatureBoundariesTest", "ArchitectureCoverageTest"], "fast", 0, 4,
         "dependency rules inside and between features", "6,4"),
    ]
    y = top + 70
    for names, badge, c1, c2, what, dash in rows:
        h = 24 + 20 * len(names)
        s.line(20, y - 6, 980, y - 6, color="#E3EAF1", sw=1)
        for k, n in enumerate(names):
            s.text(30, y + 18 + k * 19, n, size=15, color=INK, weight="bold")
        s.text(30, y + 18 + len(names) * 19, badge, size=14, color=TEST[2], style="italic")
        bx, bw = gx + c1 * cw + 6, (c2 - c1 + 1) * cw - 12
        by = y + h / 2 - 17
        s.rect(bx, by, bw, 34, TEST[0], TEST[1], sw=2, r=17, dash=dash)
        if c1 == c2:
            # One column is too narrow for the words: write them beside the bar.
            s.rect(bx + bw + 8, by + 3, len(what) * 7.9 + 16, 28, "#FFFFFF", "none", r=6)
            s.text(bx + bw + 16, by + 23, what, size=14, color=TEST[2], weight="bold")
        else:
            s.text(bx + bw / 2, by + 23, what, size=14, color=TEST[2], weight="bold", anchor="middle")
        y += h + 12
    s.text(30, y + 22, "Smallest scope at the top. Dashed: ArchUnit checks dependencies, not behaviour.", size=15,
           color=INK_SOFT, style="italic")
    s.h = y + 40
    s.save("sell-test-scope")


def max_sale_rule():
    """Maximum sale percentage exercise: which (held, sell) pairs does the proposed rule allow?"""
    s = Svg(1000, 640)
    s.title("MAXIMUM SALE PERCENTAGE · PROPOSED RULE", "Is this sale allowed?")
    # Plot area
    px, py, pw, ph = 110, 100, 600, 440
    xmax, ymax = 34, 20

    def X(v):
        return px + v / xmax * pw

    def Y(v):
        return py + ph - v / ymax * ph

    # Regions
    s.poly([(X(0), Y(0)), (X(0), Y(ymax)), (X(ymax), Y(ymax))], EXT[0], opacity=1)
    s.poly([(X(10), Y(10)), (X(20), Y(20)), (X(xmax), Y(ymax)), (X(xmax), Y(xmax / 2)), (X(20), Y(10))],
           WARN[0])
    s.poly([(X(0), Y(0)), (X(10), Y(10)), (X(20), Y(10)), (X(xmax), Y(xmax / 2)), (X(xmax), Y(0))], DOMAIN[0])
    # Grid and axes
    for v in range(0, xmax + 1, 5):
        s.line(X(v), Y(0), X(v), Y(ymax), color="#FFFFFF", sw=1)
        s.text(X(v), Y(0) + 24, str(v), size=15, color=INK_SOFT, anchor="middle")
    for v in range(0, ymax + 1, 5):
        s.line(X(0), Y(v), X(xmax), Y(v), color="#FFFFFF", sw=1)
        s.text(X(0) - 10, Y(v) + 5, str(v), size=15, color=INK_SOFT, anchor="end")
    s.rect(px, py, pw, ph, "none", LINE_SOFT, sw=1.2, r=0)
    # Boundaries
    s.line(X(0), Y(0), X(ymax), Y(ymax), color=EXT[1], sw=2.5)
    s.line(X(10), Y(10), X(20), Y(10), color=WARN[1], sw=2.5)
    s.line(X(20), Y(10), X(xmax), Y(xmax / 2), color=WARN[1], sw=2.5)
    s.text(px + pw / 2, Y(0) + 52, "shares held before the sale", size=16, color=INK, weight="bold",
           anchor="middle")
    s.add(f'<text x="{px - 62}" y="{py + ph / 2}" font-family="{FONT}" font-size="16" font-weight="bold" '
          f'fill="{INK}" text-anchor="middle" transform="rotate(-90 {px - 62} {py + ph / 2})">'
          'shares to sell</text>')
    # Region labels
    s.text(X(3), Y(17), "not enough shares", size=17, color=EXT[2], weight="bold")
    s.text(X(3), Y(15.6), "(today's rule: 409)", size=15, color=EXT[2])
    s.text(X(21.5), Y(18.2), "more than 50%", size=17, color=WARN[2], weight="bold")
    s.text(X(21.5), Y(16.8), "and more than 10", size=15, color=WARN[2])
    s.text(X(22), Y(4.5), "allowed", size=20, color=DOMAIN[2], weight="bold")
    s.text(X(27), Y(13.5) + 22, "50% line", size=14, color=WARN[2], weight="bold")
    # Example points from the exercise: E1-E4 are its Examples 1-4 (not exercise numbers).
    pts = [(3, 1, True, "E1"), (12, 10, True, "E2"), (22, 11, True, "E3"), (20, 11, False, "E4")]
    for x, y, ok, label in pts:
        colour = OK_COLOR if ok else ERR_COLOR
        s.circle(X(x), Y(y), 8, colour, "#FFFFFF", sw=2)
        # E3 sits on the rising 50% line, so its label goes below the point, in the allowed area.
        dx = -12 if label == "E4" else 12
        dy = 24 if label == "E3" else -10
        s.text(X(x) + dx, Y(y) + dy, label, size=15, color=colour, weight="bold",
               anchor="start" if dx > 0 else "end")
    s.circle(X(15), Y(12), 8, "#FFFFFF", ERR_COLOR, sw=3)
    s.text(X(15) - 12, Y(12) - 10, "FIFO-2", size=15, color=ERR_COLOR, weight="bold", anchor="end")
    # Side legend
    lx = 740
    s.text(lx, 128, "THE PROPOSED RULE", size=15, color=INK_SOFT, weight="bold")
    rows = [
        ("Sell 10 or fewer:", ["allowed if the shares exist"]),
        ("Sell more than 10:", ["at most 50% of the shares", "held before the sale"]),
        ("On the red line:", ["allowed"]),
    ]
    y = 160
    for a, lines in rows:
        s.text(lx, y, a, size=16, weight="bold")
        y += 23
        for b in lines:
            s.text(lx, y, b, size=16, color=INK_SOFT)
            y += 22
        y += 14
    s.text(lx, y + 14, "EXAMPLES 1 TO 4", size=15, color=INK_SOFT, weight="bold")
    y += 44
    for x, yy, ok, label in pts:
        colour = OK_COLOR if ok else ERR_COLOR
        s.circle(lx + 8, y - 6, 7, colour, "#FFFFFF", sw=2)
        s.text(lx + 24, y, f"{label}: hold {x}, sell {yy}", size=16, color=INK)
        y += 28
    s.circle(lx + 8, y - 6, 7, "#FFFFFF", ERR_COLOR, sw=3)
    s.text(lx + 24, y, "FIFO-2: hold 15, sell 12", size=16, color=INK)
    s.text(lx + 24, y + 22, "rejected under the new rule", size=15, color=ERR_COLOR)
    s.text(px, Y(0) + 86, "Whole shares only; one holding (one ticker) at a time.", size=15, color=INK_SOFT,
           style="italic")
    s.save("sell-max-sale-rule")


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    alice_sale()
    fifo_lot_by_lot()
    max_sale_rule()
    two_sellers()
    test_scope()
