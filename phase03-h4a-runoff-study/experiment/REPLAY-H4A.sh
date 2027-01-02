#!/usr/bin/env bash
# Complete H5 research archive + H4a source root; Java21.
# Pure arithmetic only, no downloads, game, world or checkpoint writes.
set -euo pipefail
ROOT="$(pwd)"; B="$ROOT/pilot-root/payload"
H3="$ROOT/phase03-h3-study/experiment"
H5="$ROOT/phase03-h5-drainage-study/experiment"
D="$ROOT/phase03-h4a-runoff-study/experiment"; O="$D/replay-output"
[[ ! -e "$O" ]]; mkdir "$O"
java -version;javac -version
python3 "$B/research_entry.py" verify --payload "$B"
python3 "$B/research_entry.py" build --payload "$B" --out "$O/base"
mkdir "$O/h3" "$O/h5" "$O/h4a" "$O/runtime"
javac --release 21 -cp "$O/base/classes" -d "$O/h3" "$H3/src/tw/experiment/H3AssumedRunoff.java" "$H3/src/tw/experiment/H3RunoffActualGate.java"
javac --release 21 -cp "$O/base/classes:$O/h3" -d "$O/h5" "$H5/src/tw/experiment/H5FiniteEscapeActualGate.java"
javac --release 21 -cp "$O/base/classes:$O/h3:$O/h5" -d "$O/h4a" "$D"/src/tw/experiment/*.java
python3 - "$O/runtime" "$D/runtime.sha256" "$O/base/classes" "$O/h3" "$O/h5" "$O/h4a" <<'PY'
import sys,hashlib,shutil
from pathlib import Path
target,manifest,*sources=map(Path,sys.argv[1:])
expected={};actual={}
for row in manifest.read_text().splitlines():
    sha,n=row.split(maxsplit=1)
    if n in expected:raise SystemExit("duplicate manifest")
    expected[n]=sha
for s in sources:
    for p in s.rglob('*.class'):
        n=p.relative_to(s).as_posix()
        if n in actual:raise SystemExit("duplicate class")
        actual[n]=hashlib.sha256(p.read_bytes()).hexdigest()
        q=target/n;q.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(p,q)
if actual!=expected:raise SystemExit("runtime identity mismatch")
print("UNIQUE_RUNTIME",len(actual))
PY
for mode in ea da;do for order in forward reverse;do
 java "-$mode" -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp "$O/runtime" tw.experiment.H4aMonthlyRunoffActualGate "$order" "$O/$mode-$order" > "$O/$mode-$order.stdout" 2>"$O/$mode-$order.stderr"
 echo 0 > "$O/$mode-$order.exit"
 cmp "$D/final/ea-forward.stdout" "$O/$mode-$order.stdout"
 for f in controlled-arithmetic.tsv two-month-witness.tsv;do cmp "$D/final/ea-forward/$f" "$O/$mode-$order/$f";done
done;done
