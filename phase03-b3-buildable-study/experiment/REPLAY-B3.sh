#!/usr/bin/env bash
# Complete ORIGINAL pilot-root/payload + B3 archive root, Java21.
# Default: compile minimal original+gate and replay archived numerical table.
# --resample: optional independently approved repeat of frozen two-window
# source query; NOT used during this turn, never repeat just for a score.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/phase03-b3-buildable-study/experiment"; B="$ROOT/pilot-root/payload"
MODE="${1:---verify}";[[ "$MODE" == --verify || "$MODE" == --resample ]]
O="$D/replay-output";[[ ! -e "$O" ]];mkdir "$O"
java -version;javac -version
python3 "$B/research_entry.py" verify --payload "$B"
python3 "$B/research_entry.py" build --payload "$B" --out "$O/base"
mkdir "$O/b3" "$O/runtime"
javac --release 21 -cp "$O/base/classes" -d "$O/b3" "$D/src/tw/experiment/B3BuildableActualGate.java"
python3 - "$O/runtime" "$D/minimal-runtime.sha256" "$O/base/classes" "$O/b3" <<'PY'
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
if actual!=expected:raise SystemExit("minimal runtime identity mismatch")
print("UNIQUE_RUNTIME",len(actual))
PY
if [[ "$MODE" == --resample ]];then
 # Exact once per seed, reference only. No extra seeds or performance claims.
 timeout --signal=TERM 240s java -ea -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp "$O/runtime" tw.experiment.B3BuildableActualGate "$B/fixtures" "$O/actual" >"$O/actual.stdout"
 cmp "$D/final/actual.stdout" "$O/actual.stdout"
 for f in actual-H0.tsv all-square-anchors.tsv center-profiles.tsv metrics.tsv raw-geology-context.tsv slopes.tsv;do cmp "$D/final/actual/$f" "$O/actual/$f";done
fi
# Optional table replay and rendering require existing NumPy/Matplotlib;
# numerical source Java itself has no such dependency.
for mode in normal optimized;do for order in forward reverse;do
 opts=();[[ "$mode" == optimized ]] && opts=(-O)
 python3 "${opts[@]}" "$D/replay-table.py" "$D/final/actual" "$order" >"$O/table-$mode-$order.stdout"
 cmp "$D/final/table-$mode-$order.stdout" "$O/table-$mode-$order.stdout"
done;done
