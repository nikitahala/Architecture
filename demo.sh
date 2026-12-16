#!/bin/sh
set -eu
csv=$(mktemp)
docker build --target tests -t focus:tests .
docker run --rm focus:tests
docker build -t focus:local .
docker run --rm focus:local
output=$(docker run --rm focus:local --demo Учёба)
echo "$output"
echo "$output" | grep -q '210 мин'
docker run --rm focus:local --csv Учёба > "$csv"
cat "$csv"
test "$(wc -l < "$csv")" -eq 3
rm "$csv"
docker run --rm --entrypoint sh focus:local -c 'test -f /app/focus.jar && test ! -d /work && ! command -v mvn'
