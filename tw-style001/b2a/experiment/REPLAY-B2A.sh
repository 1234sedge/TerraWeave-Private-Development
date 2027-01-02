#!/usr/bin/env bash
# From archive root. Java21 Temurin 21.0.13.1 exact replay; no old writes.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/tw-style001/b2a/experiment"; F="$ROOT/pilot-root/payload/fixtures"
OUT="$D/replay-output"
test ! -e "$OUT"; mkdir "$OUT"
java -version; javac -version
python3 pilot-root/payload/research_entry.py verify --payload pilot-root/payload
python3 pilot-root/payload/research_entry.py build --payload pilot-root/payload --out "$OUT/base"
mkdir "$OUT/overlay" "$OUT/runtime"
javac --release 21 -cp "$OUT/base/classes" -d "$OUT/overlay" "$D/overlay/tw/geo/NonVolcanicMacro.java" "$D/src/tw/geo/"*.java
(cd "$OUT/overlay" && sha256sum -c "$D/classes.sha256")
cp -a "$OUT/base/classes/." "$OUT/runtime/"
cp -a "$OUT/overlay/." "$OUT/runtime/"
(cd "$OUT/runtime" && sha256sum -c "$D/runtime.sha256")
# One runtime classpath, precisely one NonVolcanicMacro.class.
for mode in ea da; do for order in forward reverse; do
 java "-$mode" -cp "$OUT/runtime" tw.geo.HillReliefActualGate "$F/macro-grid-native.tsv" "$OUT/$mode-$order.tsv" "$order" >"$OUT/$mode-$order.stdout"
 cmp "$D/ea-forward.tsv" "$OUT/$mode-$order.tsv"
 cmp "$D/ea-forward.stdout" "$OUT/$mode-$order.stdout"
done;done
gate() {
 local n="$1"; shift
 java -ea -cp "$OUT/runtime" "$@" >"$OUT/$n.stdout"
 cmp "$D/legacy/$n.stdout" "$OUT/$n.stdout"
}
gate core-worldkey WorldKeyContract tw.core.WorldKey
gate macro-owner tw.geo.MacroOwnerActualGate
gate public-grid tw.geo.MacroGridGate "$F/macro-grid-native.tsv"
gate A2 tw.geo.ClimateSupportActualGate "$F/A2-native.tsv"
gate A2c tw.geo.PlanetaryHaloActualGate "$F/planetary-native.tsv"
gate volcanic-visible tw.geo.VisibleVolcanicGate "$F/volcanic-visible-native.tsv" "$F/volcanic-arc-ring-native.tsv"
gate volcanic-raw tw.geo.FullMacroRawGate "$F/volcanic-visible-native.tsv" "$F/volcanic-macro-novel-native.tsv"
gate s1b1-h0 tw.surface.InitialSurfaceH0Gate "$F" "$OUT/h0"
printf '%s  %s\n' ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650 "$OUT/h0/actual-h0-research.tsv" | sha256sum -c -
echo 'B2A_REPLAY_PASS conditional center research only'
