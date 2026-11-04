#!/usr/bin/env bash
# Writes a flat "coverage | <n>%" SVG badge. Red below 50, yellow below 80, green otherwise.
#
#   scripts/coverage-badge.sh <percent> <output.svg>
#
# Shell only, no network. Takes the whole percentage that scripts/coverage.sh prints.
set -euo pipefail

if [ "$#" -ne 2 ]; then
  echo "usage: $0 <percent> <output.svg>" >&2
  exit 2
fi

percent=$1
out=$2

case "$percent" in
  ''|*[!0-9]*) echo "Percent must be a whole number from 0 to 100, got: $percent" >&2; exit 2 ;;
esac
if [ "$percent" -gt 100 ]; then
  echo "Percent must be a whole number from 0 to 100, got: $percent" >&2
  exit 2
fi

if [ "$percent" -lt 50 ]; then
  colour=#e05d44 # red
elif [ "$percent" -lt 80 ]; then
  colour=#dfb317 # yellow
else
  colour=#4c1 # green
fi

label="coverage"
value="${percent}%"
label_w=68
value_w=$(( 16 + 8 * ${#value} ))
total_w=$(( label_w + value_w ))
label_x=$(( label_w / 2 ))
value_x=$(( label_w + value_w / 2 ))

mkdir -p "$(dirname "$out")"
cat > "$out" <<EOF
<svg xmlns="http://www.w3.org/2000/svg" width="${total_w}" height="20" role="img" aria-label="${label}: ${value}">
  <title>${label}: ${value}</title>
  <clipPath id="round">
    <rect width="${total_w}" height="20" rx="3" fill="#fff"/>
  </clipPath>
  <g clip-path="url(#round)">
    <rect width="${label_w}" height="20" fill="#555"/>
    <rect x="${label_w}" width="${value_w}" height="20" fill="${colour}"/>
  </g>
  <g fill="#fff" text-anchor="middle" font-family="Verdana,Geneva,DejaVu Sans,sans-serif" font-size="11">
    <text x="${label_x}" y="15" fill="#010101" fill-opacity=".3">${label}</text>
    <text x="${label_x}" y="14">${label}</text>
    <text x="${value_x}" y="15" fill="#010101" fill-opacity=".3">${value}</text>
    <text x="${value_x}" y="14">${value}</text>
  </g>
</svg>
EOF
