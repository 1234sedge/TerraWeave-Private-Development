#!/usr/bin/env bash
# Fixed parent and B3 data, archive root. Requires Java 21 and Python3.
set -euo pipefail
ROOT="$(pwd)";D="$ROOT/phase03-b4-final-bed-study/experiment";B="$ROOT/pilot-root/payload";T="$ROOT/phase03-b3-buildable-study/experiment/final/actual/actual-H0.tsv"
O="$D/replay-output";[[ ! -e "$O" ]];mkdir "$O"
sha256sum -c "$D/SOURCES.sha256"
python3 "$B/research_entry.py" verify --payload "$B"
python3 "$B/research_entry.py" build --payload "$B" --out "$O/base"
mkdir "$O/b4"
javac --release 21 -cp "$O/base/classes" -d "$O/b4" "$D/src/tw/experiment/B4FinalBedAuthorityGate.java"
python3 - "$D/runtime.sha256" "$O/base/classes" "$O/b4" <<'PY'
import sys,hashlib
from pathlib import Path
expected={}
for row in Path(sys.argv[1]).read_text().splitlines():
    sha,name=row.split(maxsplit=1)
    if name in expected:raise SystemExit("duplicate expected class")
    expected[name]=sha
actual={}
for root in map(Path,sys.argv[2:]):
    for p in root.rglob('*.class'):
        n=p.relative_to(root).as_posix()
        if n in actual:raise SystemExit("duplicate runtime class")
        actual[n]=hashlib.sha256(p.read_bytes()).hexdigest()
if actual!=expected:raise SystemExit("runtime class identity mismatch")
print("UNIQUE_RUNTIME",len(actual))
PY
for mode in ea-forward ea-reverse da-forward da-reverse;do
 java "-${mode%%-*}" -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp "$O/base/classes:$O/b4" tw.experiment.B4FinalBedAuthorityGate "${mode#*-}" "$T" "$O/$mode" >"$O/$mode.stdout" 2>"$O/$mode.stderr"
 cmp "$D/final/ea-forward.stdout" "$O/$mode.stdout"
 diff -r "$D/final/ea-forward" "$O/$mode"
done
