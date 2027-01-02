#!/usr/bin/env bash
# From fixed source archive root, Java21. Research only. No checkpoint writes.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/phase03-erosion-study/experiment"; B="$ROOT/pilot-root/payload"; O="$D/replay-output"
[[ ! -e "$O" ]];mkdir "$O"
java -version;javac -version
python3 "$B/research_entry.py" verify --payload "$B"
python3 "$B/research_entry.py" build --payload "$B" --out "$O/base"
mkdir "$O/e1" "$O/runtime"
javac --release 21 -cp "$O/base/classes" -d "$O/e1" "$D"/src/tw/experiment/*.java
python3 - "$O/runtime" "$D/runtime.sha256" "$O/base/classes" "$O/e1" <<'PY'
import sys,hashlib,shutil
from pathlib import Path
target,manifest,*source=map(Path,sys.argv[1:])
expected={};actual={}
for row in manifest.read_text().splitlines():
    sha,name=row.split(maxsplit=1)
    if name in expected:raise SystemExit('duplicate runtime manifest')
    expected[name]=sha
for directory in source:
    for p in directory.rglob('*.class'):
        n=p.relative_to(directory).as_posix()
        if n in actual:raise SystemExit('duplicate class')
        actual[n]=hashlib.sha256(p.read_bytes()).hexdigest()
        dst=target/n;dst.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(p,dst)
if actual!=expected:raise SystemExit('runtime set/content mismatch')
print('UNIQUE_RUNTIME',len(actual))
PY
for mode in ea da;do for order in forward reverse;do
 rev=false; [[ "$order" == reverse ]] && rev=true
 java "-$mode" -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp "$O/runtime" tw.experiment.E1SlopeTransportActualGate "$rev" "$O/$mode-$order.tsv" >"$O/$mode-$order.stdout"
 cmp "$D/final/ea-forward.tsv" "$O/$mode-$order.tsv"
 cmp "$D/final/ea-forward.stdout" "$O/$mode-$order.stdout"
done;done
java -ea -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp "$O/runtime" tw.land.LandCouplingRisk >"$O/land.stdout"
cmp "$D/final/land.stdout" "$O/land.stdout"
