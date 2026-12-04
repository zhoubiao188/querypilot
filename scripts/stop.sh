#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."

for file in .run/*.pid; do
  [ -e "$file" ] || continue
  pid="$(cat "$file")"
  if kill -0 "$pid" 2>/dev/null; then
    kill "$pid" 2>/dev/null || true
    echo "stopped pid $pid ($file)"
  fi
  rm -f "$file"
done

echo "done"
