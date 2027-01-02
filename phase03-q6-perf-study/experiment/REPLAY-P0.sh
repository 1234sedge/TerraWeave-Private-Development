#!/usr/bin/env bash
# Reproduce once only when an independent new measurement is explicitly agreed.
# Run from archived source root with already rebuilt fixed I2 runtime path.
# No game, no extra seed, no automatic re-run. Original numbers not expected
# bitwise as elapsed time; exact actual-readback hash must agree.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/phase03-q6-perf-study/experiment"; I="$ROOT/phase03-chunk-contract-study/experiment"
R="${1:?provide already validated I2 unique runtime path}"; OUT="$D/replay-output"
[[ ! -e "$OUT" ]]; mkdir "$OUT" "$OUT/classes" "$OUT/runtime"
java -version; javac -version
python3 - "$R" "$I/runtime.sha256" <<'PY'
from pathlib import Path
from hashlib import sha256
import sys
r,m=map(Path,sys.argv[1:])
expected={l.split(maxsplit=1)[1]:l.split(maxsplit=1)[0] for l in m.read_text().splitlines()}
actual={p.relative_to(r).as_posix():sha256(p.read_bytes()).hexdigest() for p in r.rglob('*.class')}
assert actual==expected
PY
javac --release 21 -cp "$R" -d "$OUT/classes" "$D/src/tw/experiment/P0ActualCorePerf.java"
python3 - "$OUT/runtime" "$D/runtime.sha256" "$R" "$OUT/classes" <<'PY'
from pathlib import Path
from hashlib import sha256
import sys,shutil
t,m,*source=map(Path,sys.argv[1:])
expected={l.split(maxsplit=1)[1]:l.split(maxsplit=1)[0] for l in m.read_text().splitlines()}
actual={}
for src in source:
 for f in src.rglob('*.class'):
  n=f.relative_to(src).as_posix();assert n not in actual
  actual[n]=sha256(f.read_bytes()).hexdigest()
  q=t/n;q.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(f,q)
assert actual==expected
PY
{ time timeout --signal=TERM 240s java -ea -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp "$OUT/runtime" tw.experiment.P0ActualCorePerf "$I/final/ea-forward.tsv" "$OUT/run"; } >"$OUT/run.stdout" 2>"$OUT/run.stderr"
cmp "$D/evidence/run/actual-readback.tsv" "$OUT/run/actual-readback.tsv"
jfr summary "$OUT/run/measurement.jfr" > "$OUT/jfr-summary.txt"
