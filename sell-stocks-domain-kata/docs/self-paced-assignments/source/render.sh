#!/usr/bin/env bash
# Builds the self-paced exercise PDFs from the Markdown sources in this folder,
# and the specification PDF from ../spec/sell-stocks-spec.md.
# Needs pandoc 3, Google Chrome (or Chromium; set CHROME to its binary) and
# Python 3 with PyMuPDF.
#
#   ./render.sh                 build all four exercises and the specification
#   ./render.sh exercise-4      build one
#   ./render.sh spec            build only the specification
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT="$(cd "$HERE/.." && pwd)"
CHROME="${CHROME:-/Applications/Google Chrome.app/Contents/MacOS/Google Chrome}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

names=("$@")
if [[ ${#names[@]} -eq 0 ]]; then
  names=(exercise-1 exercise-2 exercise-3 exercise-4 spec)
fi

# The specification has no front matter: its first heading is the title. It uses
# the handout style of scripts/handouts, which turns that heading into the title.
build_spec() {
  local handouts="$HERE/../../../../scripts/handouts" md="$OUT/spec/sell-stocks-spec.md"
  (cd "$handouts" && HANDOUT_TMP="$TMP" HANDOUT_DIR="$handouts" pandoc "$md" --from gfm --to html5 \
      --standalone --lua-filter handout.lua --template handout.html --css handout.css \
      --metadata kicker="Sell Stocks Domain Kata" --embed-resources --output "$TMP/spec.html")
  "$CHROME" --headless --disable-gpu --no-first-run --user-data-dir="$TMP/profile" \
      --no-pdf-header-footer --print-to-pdf="$TMP/spec.pdf" "file://$TMP/spec.html" 2>/dev/null
  python3 "$handouts/finish-pdf.py" "$TMP/spec.pdf" "$OUT/spec/sell-stocks-spec.pdf" "$md"
  echo "built $OUT/spec/sell-stocks-spec.pdf"
}

for name in "${names[@]}"; do
  if [[ "$name" == spec ]]; then
    build_spec
    continue
  fi
  (cd "$HERE" && pandoc "$name.md" --from markdown --to html5 --standalone \
      --template assignment.html --css assignment.css --embed-resources \
      --output "$TMP/$name.html")
  "$CHROME" --headless --disable-gpu --no-first-run --user-data-dir="$TMP/profile" \
      --no-pdf-header-footer --print-to-pdf="$TMP/$name.pdf" "file://$TMP/$name.html" 2>/dev/null
  python3 "$HERE/set-pdf-metadata.py" "$TMP/$name.pdf" "$OUT/$name-self-paced-assignment.pdf" "$HERE/$name.md"
  echo "built $OUT/$name-self-paced-assignment.pdf"
done
