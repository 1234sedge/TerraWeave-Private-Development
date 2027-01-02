#!/usr/bin/env bash
# Run from the root of the archived project, Java21 Temurin 21.0.13.1 preferred.
# No old source/class directories modified. Performance is not rerun here.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/tw-style001/b1/experiment"
OUT="$D/replay-output"
test ! -e "$OUT"
mkdir "$OUT"
java -version; javac -version
python3 pilot-root/payload/research_entry.py verify --payload pilot-root/payload
python3 pilot-root/payload/research_entry.py build --payload pilot-root/payload --out "$OUT/base"
mkdir "$OUT/classes"
javac --release 21 -cp "$OUT/base/classes" -d "$OUT/classes" "$D"/src/tw/style/experiment/*.java
(cd "$OUT/classes" && sha256sum -c "$D/classes.sha256")
for mode in ea da; do
 for order in forward reverse; do
  java "-$mode" -cp "$OUT/classes:$OUT/base/classes" tw.style.experiment.StyleConfigActualGate \
    pilot-root/payload/fixtures "$OUT/$mode-$order.tsv" "$order" >"$OUT/$mode-$order.stdout"
  cmp "$D/actual-forward.tsv" "$OUT/$mode-$order.tsv"
  cmp "$D/forward.stdout" "$OUT/$mode-$order.stdout"
 done
done
java -cp "$OUT/base/classes" WorldKeyContract tw.core.WorldKey >"$OUT/old-worldkey.stdout"
cmp "$D/old-worldkey.stdout" "$OUT/old-worldkey.stdout"
java -ea -cp "$OUT/base/classes" tw.surface.InitialSurfaceH0Gate pilot-root/payload/fixtures "$OUT/old-h0" >"$OUT/old-h0.stdout"
cmp "$D/old-h0.stdout" "$OUT/old-h0.stdout"
printf '%s  %s\n' ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650 "$OUT/old-h0/actual-h0-research.tsv" | sha256sum -c -
echo "STYLE-B1_REPLAY_PASS (conditional research only)"
