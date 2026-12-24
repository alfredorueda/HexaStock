#!/usr/bin/env bash
# ---------------------------------------------------------------------------
# render-diagram.sh — Render a single PlantUML file to SVG and PNG using Docker.
#
# Usage:   ./scripts/render-diagram.sh <INPUT_FILE> <OUTPUT_DIR>
#
# Example: ./scripts/render-diagram.sh doc/diagrams/figure-workflow.puml doc/diagrams/Rendered
#
# Generates figure-workflow.svg and figure-workflow.png inside the output directory.
# The input file must be inside this repository, because the diagrams include the
# shared style from doc/diagrams/style. A diagram with an error writes no picture.
# Exits non-zero if any rendering step fails.
# ---------------------------------------------------------------------------
set -euo pipefail

# ── Configuration ──────────────────────────────────────────────────────────
PLANTUML_IMAGE="plantuml/plantuml:latest"
REPO_ROOT="$(cd "$(dirname "$0")/.." && pwd -P)"

# ── Argument validation ───────────────────────────────────────────────────
if [ $# -ne 2 ]; then
  echo "Usage: $0 <INPUT_FILE> <OUTPUT_DIR>"
  echo "  INPUT_FILE  Path to a .puml or .plantuml file"
  echo "  OUTPUT_DIR  Directory where SVG and PNG will be saved"
  exit 1
fi

INPUT_FILE="$1"
OUTPUT_DIR="$2"

if [ ! -f "$INPUT_FILE" ]; then
  echo "Error: input file not found: $INPUT_FILE"
  exit 1
fi

# ── Resolve absolute paths (works on both Linux and macOS) ────────────────
INPUT_ABS="$(cd "$(dirname "$INPUT_FILE")" && pwd -P)/$(basename "$INPUT_FILE")"
INPUT_REL="${INPUT_ABS#"$REPO_ROOT"/}"
INPUT_NAME="$(basename "$INPUT_ABS")"
BASE_NAME="${INPUT_NAME%.*}"

if [ "$INPUT_REL" = "$INPUT_ABS" ]; then
  echo "Error: input file is not inside the repository: $INPUT_FILE"
  exit 1
fi

# Create output directory if it does not exist
mkdir -p "$OUTPUT_DIR"
OUTPUT_ABS="$(cd "$OUTPUT_DIR" && pwd)"

# ── Friendly log ──────────────────────────────────────────────────────────
echo "Rendering: $INPUT_NAME"
echo "  → ${BASE_NAME}.svg"
echo "  → ${BASE_NAME}.png"

# ── SVG rendering ─────────────────────────────────────────────────────────
if docker run --rm \
     -v "${REPO_ROOT}:/repo:ro" \
     -v "${OUTPUT_ABS}:/output" \
     "$PLANTUML_IMAGE" \
     -failfast2 \
     -tsvg \
     -o "/output" \
     "/repo/${INPUT_REL}"; then
  echo "SVG OK"
else
  echo "SVG FAILED"
  exit 1
fi

# ── PNG rendering ─────────────────────────────────────────────────────────
if docker run --rm \
     -v "${REPO_ROOT}:/repo:ro" \
     -v "${OUTPUT_ABS}:/output" \
     "$PLANTUML_IMAGE" \
     -failfast2 \
     -tpng \
     -o "/output" \
     "/repo/${INPUT_REL}"; then
  echo "PNG OK"
else
  echo "PNG FAILED"
  exit 1
fi
