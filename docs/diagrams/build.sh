#!/usr/bin/env bash
# Build every diagram: <name>.tex -> out/<name>.pdf (thesis) and out/<name>.png (slides, 300 dpi).
# Needs MiKTeX or TeX Live (pdflatex, pdftoppm). Usage from this folder: bash build.sh [name ...]
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p out build
# MiKTeX: fail on a missing package instead of waiting in an install dialog.
extra=()
pdflatex --version | grep -q MiKTeX && extra=(--disable-installer)
names=("$@")
if [ ${#names[@]} -eq 0 ]; then
  for f in *.tex; do [ "$f" != style.tex ] && names+=("${f%.tex}"); done
fi
for n in "${names[@]}"; do
  pdflatex "${extra[@]}" -interaction=nonstopmode -halt-on-error -output-directory=build "$n.tex" > "build/$n.out" \
    || { echo "FAILED: $n (see build/$n.log)"; tail -20 "build/$n.log"; exit 1; }
  cp "build/$n.pdf" "out/$n.pdf"
  pdftoppm -r 300 -png -singlefile "out/$n.pdf" "out/$n"
  echo "ok: $n"
done
