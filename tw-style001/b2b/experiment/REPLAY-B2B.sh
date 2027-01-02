#!/usr/bin/env bash
# From archive root; Temurin Java 21.0.13.1, no old source writes.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/tw-style001/b2b/experiment"; BASE="$ROOT/pilot-root/payload"
OUT="$D/replay-output"; test ! -e "$OUT"; mkdir "$OUT"
java -version; javac -version
python3 "$BASE/research_entry.py" verify --payload "$BASE"
python3 "$BASE/research_entry.py" build --payload "$BASE" --out "$OUT/base"
mkdir "$OUT/overlay" "$OUT/runtime"
javac --release 21 -cp "$OUT/base/classes" -d "$OUT/overlay" "$D/overlay/tw/core/WorldKey.java" "$D/overlay/tw/geo/NonVolcanicMacro.java" "$D/src/tw/core/HillResearchRule.java" "$D/src/tw/geo/HillRuleActualGate.java"
(cd "$OUT/overlay" && sha256sum -c "$D/classes.sha256")
cp -a "$OUT/base/classes/." "$OUT/runtime/"
cp -a "$OUT/overlay/." "$OUT/runtime/"
(cd "$OUT/runtime" && sha256sum -c "$D/runtime.sha256")
JFLAGS=(-XX:ActiveProcessorCount=2 -XX:-UsePerfData -Xmx768m -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8)
for mode in ea da; do for order in forward reverse; do
 N="$OUT/$mode-$order";mkdir "$N"
 java "${JFLAGS[@]}" "-$mode" -cp "$OUT/runtime" tw.geo.HillRuleActualGate "$ROOT/tw-style001/b2a/experiment/ea-forward.tsv" "$BASE/fixtures" "$N" "$order" >"$N.stdout"
 cmp "$D/ea-forward/actual.tsv" "$N/actual.tsv"
 cmp "$D/ea-forward/halo.tsv" "$N/halo.tsv"
 cmp "$D/ea-forward.stdout" "$N.stdout"
done;done
mkdir "$OUT/legacy" "$OUT/legacy/empty-sourcepath"
python3 -I -B -c "import runpy,sys; from pathlib import Path; g=runpy.run_path(sys.argv[1],run_name='tw_gates'); g['gates'](Path(sys.argv[2]),Path(sys.argv[3]),Path(sys.argv[4]),sys.argv[5])" "$BASE/research_entry.py" "$BASE" "$OUT/legacy" "$OUT/runtime" "$(command -v java)" > "$OUT/legacy.stdout"
test "$(grep -c '^GATE_PASS ' "$OUT/legacy.stdout")" -eq 47
python3 "$D/check-geography.py" "$D/legacy-geography.expected.tsv" "$OUT/legacy" "$OUT/geography-28.tsv"
for mode in ea da;do for order in forward reverse;do
 java "${JFLAGS[@]}" "-$mode" -cp "$OUT/runtime" tw.climate.LocalThermalPilotActualGate "$order" >"$OUT/pilot-$mode-$order.stdout"
 printf '%s  %s\n' 7d403b9880b43856f3a775f3adb1c4a978b9ee93eaaf7bc5ec023eded46d819b "$OUT/pilot-$mode-$order.stdout" | sha256sum -c -
done;done
REF="$ROOT/TW010/stable/extracted/snapshot/research/S2b3c2.2/reference"
java "${JFLAGS[@]}" -ea -cp "$OUT/runtime" tw.core.SolarForcingActualGate "$REF/wind.tsv" "$REF/root.tsv" >"$OUT/solar.stdout"
printf '%s  %s\n' 0ec7bc08a1555cec83f7aa97989984bc6d47fad1f9a99a69abe31b124fb518f7 "$OUT/solar.stdout" | sha256sum -c -
java "${JFLAGS[@]}" -ea -cp "$OUT/runtime" tw.geo.LocalTerrainSupportActualGate "$REF" "$BASE/fixtures/s2b2e-gold-prior-overlap.tsv" forward >"$OUT/local.stdout"
printf '%s  %s\n' 5e8b4078b1d31615f8690a2cb827fa8fbb6ab917d218049c99357eceb4e500ce "$OUT/local.stdout" | sha256sum -c -
echo 'B2B_REPLAY_PASS isolated research only'
