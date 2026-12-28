#!/usr/bin/env python3
"""Draw the 16:9 card covers used on the book home page (doc/BOOK-HOME.md).

Standard library only. Writes Rendered/home-card-<name>.svg next to this script.
Convert and publish from the repository root:

    python3 doc/learning/diagrams/home-cards.py
    for f in doc/learning/diagrams/Rendered/home-card-*.svg; do
      rsvg-convert -w 1600 -h 900 "$f" -o "${f%.svg}.png"
      cp "${f%.svg}.png" .gitbook/assets/
    done

Colors come from the shared diagram style (doc/diagrams/style/hexastock-style.puml).
"""
import math
import os

W, H = 1600, 900
FONT = "Helvetica, Arial, sans-serif"

INK = "#1B2B3C"
LINE = "#566B84"
BRAND = "#0A7584"
DOMAIN = ("#DFF3E5", "#2E9A5C")
APP = ("#E1ECFB", "#3A76CF")
PORT = ("#F6F9FF", "#3A76CF")
IN = ("#FFE8D0", "#E07A12")
OUT = ("#EEE6FC", "#8556D0")
EXT = ("#EDF0F3", "#85929F")
FEATURE = ("#E9F0F7", "#4F6F8F")
TEST = ("#D8F1F2", "#11939A")
WARN = ("#FCE4DE", "#DA5741")
KEY = ("#FFF6B5", "#A68400")
SOFT = "#DCE5EE"


def hexagon_points(cx, cy, r, squash=1.0):
    """Flat-top hexagon (points left and right); squash < 1 makes it lower."""
    pts = []
    for k in range(6):
        a = math.radians(60 * k)
        pts.append((cx + r * math.cos(a), cy + r * math.sin(a) * squash))
    return " ".join(f"{x:.1f},{y:.1f}" for x, y in pts)


def hexagon(cx, cy, r, fill, stroke, width=8, squash=1.0):
    return (f'<polygon points="{hexagon_points(cx, cy, r, squash)}" fill="{fill}" '
            f'stroke="{stroke}" stroke-width="{width}" stroke-linejoin="round"/>')


def rect(x, y, w, h, fill, stroke, rx=18, width=6, extra=""):
    return (f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{fill}" '
            f'stroke="{stroke}" stroke-width="{width}" {extra}/>')


def text(x, y, s, size=56, fill=INK, weight="bold", anchor="middle", family=FONT):
    return (f'<text x="{x}" y="{y}" font-family="{family}" font-size="{size}" '
            f'font-weight="{weight}" fill="{fill}" text-anchor="{anchor}" '
            f'dominant-baseline="alphabetic">{s}</text>')


def arrow(x1, y1, x2, y2, color=BRAND, width=14, head=34):
    ang = math.atan2(y2 - y1, x2 - x1)
    bx, by = x2 - head * math.cos(ang), y2 - head * math.sin(ang)
    lx, ly = bx + head * 0.6 * math.cos(ang + math.pi / 2), by + head * 0.6 * math.sin(ang + math.pi / 2)
    rx_, ry_ = bx + head * 0.6 * math.cos(ang - math.pi / 2), by + head * 0.6 * math.sin(ang - math.pi / 2)
    return (f'<line x1="{x1}" y1="{y1}" x2="{bx:.1f}" y2="{by:.1f}" stroke="{color}" '
            f'stroke-width="{width}" stroke-linecap="round"/>'
            f'<polygon points="{x2},{y2} {lx:.1f},{ly:.1f} {rx_:.1f},{ry_:.1f}" fill="{color}"/>')


def canvas(bg, accent, body):
    """A soft background in the role color, a faint hexagon pattern and the motif."""
    pattern = "".join(
        f'<polygon points="{hexagon_points(x, y, 70)}" fill="none" stroke="{accent}" '
        f'stroke-opacity="0.10" stroke-width="3"/>'
        for x in range(-40, W + 120, 210) for y in (60 + (x // 210 % 2) * 120, 300 + (x // 210 % 2) * 120,
                                                    540 + (x // 210 % 2) * 120, 780 + (x // 210 % 2) * 120))
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">'
            f'<defs><linearGradient id="bg" x1="0" y1="0" x2="1" y2="1">'
            f'<stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="{bg}"/></linearGradient></defs>'
            f'<rect width="{W}" height="{H}" fill="url(#bg)"/>{pattern}{body}</svg>')


def share_row(x, y, sold, kept, size=86, gap=14):
    out = []
    for i in range(sold + kept):
        # Yellow = sold, green = kept: the same encoding as the Stage 1 and Stage 3 charts.
        fill, stroke = (KEY[0], KEY[1]) if i < sold else (DOMAIN[0], DOMAIN[1])
        out.append(rect(x + i * (size + gap), y, size, size, fill, stroke, rx=12, width=4))
    return "".join(out)


def card_start_here():
    body = [
        text(48, 265, "Lot 1", 98, INK, anchor="start"),
        share_row(340, 200, 10, 0),
        text(48, 430, "Lot 2", 98, INK, anchor="start"),
        share_row(340, 360, 2, 3),
        text(900, 430, "3 kept", 98, "#3F536A", weight="normal", anchor="start"),
        arrow(800, 520, 800, 600, BRAND),
        rect(240, 620, 1120, 174, KEY[0], KEY[1], rx=75, width=8),
        text(800, 739, "Cash +1800.00", 110, INK),
    ]
    return canvas(EXT[0], EXT[1], "".join(body))


def card_lai_to_dsi():
    layers = [IN, APP, DOMAIN, OUT]
    body = []
    for i, (fill, stroke) in enumerate(layers):
        body.append(rect(170, 210 + i * 130, 440, 104, fill, stroke, rx=20, width=7))
    body.append(text(390, 130, "Layers", 108, INK))
    body.append(arrow(680, 450, 900, 450, BRAND, width=18, head=46))
    body.append(hexagon(1200, 450, 300, OUT[0], OUT[1], width=8, squash=0.78))
    body.append(hexagon(1200, 450, 205, APP[0], APP[1], width=8, squash=0.78))
    body.append(hexagon(1200, 450, 110, DOMAIN[0], DOMAIN[1], width=8, squash=0.78))
    body.append(text(1200, 130, "Hexagon", 108, INK))
    return canvas(APP[0], APP[1], "".join(body))


def card_sell_path():
    xs = [170 + i * 157 for i in range(9)]
    ys = [520 - 120 * math.sin(i * math.pi / 4) for i in range(9)]
    path = "M " + " L ".join(f"{x:.0f},{y:.0f}" for x, y in zip(xs, ys))
    body = [f'<path d="{path}" fill="none" stroke="{BRAND}" stroke-width="16" stroke-linecap="round" '
            f'stroke-linejoin="round"/>']
    for i, (x, y) in enumerate(zip(xs, ys), start=1):
        fill, stroke = (DOMAIN if i <= 3 else APP)
        body.append(f'<circle cx="{x:.0f}" cy="{y:.0f}" r="66" fill="{fill}" stroke="{stroke}" stroke-width="8"/>')
        body.append(text(x, y + 29, str(i), 94, INK))
    body.append(text(800, 192, "One sale, nine stages", 106, INK))
    return canvas(DOMAIN[0], DOMAIN[1], "".join(body))


def card_architecture():
    body = [
        hexagon(245, 400, 165, FEATURE[0], FEATURE[1], width=9, squash=0.8),
        hexagon(245, 400, 88, DOMAIN[0], DOMAIN[1], width=8, squash=0.8),
        hexagon(770, 400, 270, FEATURE[0], FEATURE[1], width=9, squash=0.8),
        hexagon(770, 400, 135, DOMAIN[0], DOMAIN[1], width=8, squash=0.8),
        hexagon(1355, 400, 165, FEATURE[0], FEATURE[1], width=9, squash=0.8),
        hexagon(1355, 400, 88, DOMAIN[0], DOMAIN[1], width=8, squash=0.8),
        rect(440, 365, 120, 70, PORT[0], PORT[1], rx=35, width=8),
        rect(980, 365, 120, 70, PORT[0], PORT[1], rx=35, width=8),
        arrow(1108, 400, 1182, 400, BRAND, width=14, head=34),
        text(800, 130, "Three features", 106, INK),
        rect(170, 704, 1260, 143, DOMAIN[0], DOMAIN[1], rx=24, width=7),
        text(800, 808, "Shared kernel", 100, INK),
    ]
    return canvas(FEATURE[0], FEATURE[1], "".join(body))


def card_labs():
    body = [rect(470, 130, 660, 680, "#FFFFFF", IN[1], rx=30, width=9),
            rect(670, 95, 260, 80, IN[0], IN[1], rx=20, width=8)]
    rows = [(True, "spec"), (True, "test"), (False, "code")]
    for i, (done, label) in enumerate(rows):
        y = 270 + i * 170
        if done:
            body.append(rect(560, y - 50, 100, 100, TEST[0], TEST[1], rx=18, width=7))
            body.append(f'<polyline points="582,{y} 604,{y + 24} 642,{y - 26}" fill="none" '
                        f'stroke="#23884F" stroke-width="14" stroke-linecap="round" stroke-linejoin="round"/>')
        else:
            body.append(rect(560, y - 50, 100, 100, "#FFFFFF", LINE, rx=18, width=7))
        body.append(text(713, y+34, label, 102, INK, anchor="start"))
    return canvas(IN[0], IN[1], "".join(body))


def card_api():
    body = []
    for i, (verb, path, (fill, stroke)) in enumerate([
        ("POST", "/api/portfolios", OUT), ("GET", "/api/portfolios", APP)
    ]):
        y = 187 + i * 294
        body.append(rect(54, y, 398, 200, fill, stroke, rx=98, width=8))
        body.append(text(253, y + 136, verb, 112, INK))
        body.append(text(502, y + 136, path, 116, INK, anchor="start"))
    return canvas(OUT[0], OUT[1], "".join(body))


CARDS = {
    "start-here": card_start_here,
    "lai-to-dsi": card_lai_to_dsi,
    "sell-path": card_sell_path,
    "architecture": card_architecture,
    "labs": card_labs,
    "api": card_api,
}

if __name__ == "__main__":
    out_dir = os.path.join(os.path.dirname(os.path.abspath(__file__)), "Rendered")
    os.makedirs(out_dir, exist_ok=True)
    for name, draw in CARDS.items():
        with open(os.path.join(out_dir, f"home-card-{name}.svg"), "w", encoding="utf-8") as f:
            f.write(draw())
        print(f"home-card-{name}.svg")
