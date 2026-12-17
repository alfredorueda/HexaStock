#!/usr/bin/env bash
# Builds CI_DEMO_SCRIPT.pdf and CI_DISCIPLINE_WALKTHROUGH.pdf from the Markdown
# files of the same name in the repository root.
#
# Needs pandoc 3, Google Chrome (or Chromium; set CHROME to its binary), the
# Mermaid CLI (mmdc; set MMDC if it is not on the PATH) and Python 3 with PyMuPDF.
#
#   scripts/handouts/render.sh
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT="$(cd "$HERE/../.." && pwd)"
CHROME="${CHROME:-/Applications/Google Chrome.app/Contents/MacOS/Google Chrome}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
export HANDOUT_TMP="$TMP" HANDOUT_DIR="$HERE"

build() {
  local name="$1" kicker="$2"
  (cd "$HERE" && pandoc "$ROOT/$name.md" --from gfm --to html5 --standalone \
      --lua-filter handout.lua \
      --template handout.html --css handout.css --metadata kicker="$kicker" \
      --embed-resources --output "$TMP/$name.html")
  "$CHROME" --headless --disable-gpu --no-first-run --user-data-dir="$TMP/profile" \
      --no-pdf-header-footer --print-to-pdf="$TMP/$name.pdf" "file://$TMP/$name.html" 2>/dev/null
  python3 "$HERE/finish-pdf.py" "$TMP/$name.pdf" "$ROOT/$name.pdf" "$ROOT/$name.md"
  echo "built $name.pdf"
}

build CI_DEMO_SCRIPT "CI classroom demonstration"
build CI_DISCIPLINE_WALKTHROUGH "CI walkthrough"
