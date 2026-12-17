#!/usr/bin/env bash
# Builds the self-paced exercise PDFs from the Markdown sources in this folder.
# Needs pandoc 3 and Google Chrome (or Chromium; set CHROME to its binary).
#
#   ./render.sh                 build all four exercises
#   ./render.sh exercise-4      build one
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
OUT="$(cd "$HERE/.." && pwd)"
CHROME="${CHROME:-/Applications/Google Chrome.app/Contents/MacOS/Google Chrome}"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT

names=("$@")
if [[ ${#names[@]} -eq 0 ]]; then
  names=(exercise-1 exercise-2 exercise-3 exercise-4)
fi

for name in "${names[@]}"; do
  (cd "$HERE" && pandoc "$name.md" --from markdown --to html5 --standalone \
      --template assignment.html --css assignment.css --embed-resources \
      --output "$TMP/$name.html")
  "$CHROME" --headless --disable-gpu --no-first-run --user-data-dir="$TMP/profile" \
      --no-pdf-header-footer --print-to-pdf="$TMP/$name.pdf" "file://$TMP/$name.html" 2>/dev/null
  python3 "$HERE/set-pdf-metadata.py" "$TMP/$name.pdf" "$OUT/$name-self-paced-assignment.pdf" "$HERE/$name.md"
  echo "built $OUT/$name-self-paced-assignment.pdf"
done
