#!/usr/bin/env bash
# Builds the four kata exercise PDFs from the Markdown sources in this folder,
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

# Chrome sometimes stops answering when it starts: give it one minute, three times.
print_pdf() {  # <page.html> <page.pdf>
  for _ in 1 2 3; do
    rm -rf "$TMP/profile"
    if python3 - "$CHROME" --headless --disable-gpu --no-first-run --user-data-dir="$TMP/profile" \
        --no-pdf-header-footer --print-to-pdf="$2" "file://$1" <<'PY'
import subprocess, sys
try:
    sys.exit(subprocess.run(sys.argv[1:], stderr=subprocess.DEVNULL, timeout=60).returncode)
except subprocess.TimeoutExpired:
    sys.exit("Chrome did not answer in one minute")
PY
    then return 0; fi
  done
  echo "Chrome could not print $1" >&2
  return 1
}

names=("$@")
if [[ ${#names[@]} -eq 0 ]]; then
  names=(exercise-1 exercise-2 exercise-3 exercise-4 spec)
fi

# The specification has no front matter: title-from-h1.lua takes its first heading
# as the title, and the cover says "Specification" instead of "Build the Hexagon Step by Step".
build_spec() {
  (cd "$HERE" && pandoc "$OUT/spec/sell-stocks-spec.md" --from gfm --to html5 --standalone \
      --lua-filter title-from-h1.lua --template assignment.html --css assignment.css \
      --resource-path=".:$OUT/spec" \
      --metadata kicker="Specification" --metadata bodyclass="spec" \
      --metadata subtitle="The requirements: preconditions, the FIFO rule, the money definitions and the acceptance criteria AC-01 to AC-24" \
      --metadata footer="Sell Stocks Kata — Specification" \
      --embed-resources --output "$TMP/spec.html")
  print_pdf "$TMP/spec.html" "$TMP/spec.pdf"
  python3 "$HERE/set-pdf-metadata.py" "$TMP/spec.pdf" "$OUT/spec/sell-stocks-spec.pdf" "$OUT/spec/sell-stocks-spec.md"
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
  print_pdf "$TMP/$name.html" "$TMP/$name.pdf"
  python3 "$HERE/set-pdf-metadata.py" "$TMP/$name.pdf" "$OUT/$name-self-paced-assignment.pdf" "$HERE/$name.md"
  echo "built $OUT/$name-self-paced-assignment.pdf"
done
