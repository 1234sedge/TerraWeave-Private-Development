#!/usr/bin/env bash
# From complete H3+H5 source archive root, Java21. No precompiled input.
# No game, checkpoint writes, new production mechanism or additional seed.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/phase03-h5-drainage-study/experiment"; B="$ROOT/pilot-root/payload"
H="$ROOT/phase03-h3-study/experiment"; O="$D/replay-output"
[[ ! -e "$O" ]]; mkdir "$O"
java -version; javac -version
python3 "$B/research_entry.py" verify --payload "$B"
python3 "$B/research_entry.py" build --payload "$B" --out "$O/base"
mkdir "$O/h3" "$O/h5" "$O/runtime"
javac --release 21 -cp "$O/base/classes" -d "$O/h3" "$H/src/tw/experiment/H3AssumedRunoff.java" "$H/src/tw/experiment/H3RunoffActualGate.java"
javac --release 21 -cp "$O/base/classes:$O/h3" -d "$O/h5" "$D/src/tw/experiment/H5FiniteEscapeActualGate.java"
python3 - "$O/runtime" "$D/runtime.sha256" "$O/base/classes" "$O/h3" "$O/h5" <<'PY'
import sys,hashlib,shutil
from pathlib import Path
target,manifest,*sources=map(Path,sys.argv[1:])
expected={};actual={}
for row in manifest.read_text().splitlines():
    sha,n=row.split(maxsplit=1)
    if n in expected:raise SystemExit('duplicate manifest')
    expected[n]=sha
for source in sources:
    for p in source.rglob('*.class'):
        n=p.relative_to(source).as_posix()
        if n in actual:raise SystemExit('duplicate runtime class')
        actual[n]=hashlib.sha256(p.read_bytes()).hexdigest()
        dst=target/n;dst.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(p,dst)
if actual!=expected:raise SystemExit('class identity mismatch')
print('UNIQUE_RUNTIME',len(actual))
PY
for mode in ea da;do for order in forward reverse;do
 java "-$mode" -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp "$O/runtime" tw.experiment.H5FiniteEscapeActualGate "$order" "$O/$mode-$order" >"$O/$mode-$order.stdout" 2>"$O/$mode-$order.stderr"
 echo 0 >"$O/$mode-$order.exit"
 cmp "$D/final/ea-forward.stdout" "$O/$mode-$order.stdout"
 for f in nodes.tsv paths.tsv basins.tsv;do cmp "$D/final/ea-forward/$f" "$O/$mode-$order/$f";done
done;done
python3 "$D/compare-h3.py" "$H/ea-forward.tsv" "$O/ea-forward/nodes.tsv"
