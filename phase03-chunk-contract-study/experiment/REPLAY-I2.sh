#!/usr/bin/env bash
# From I1+I2 source archive root. Java21. No game, no production/source writes.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/phase03-chunk-contract-study/experiment"
I="$ROOT/phase03-integration-study/experiment"; OUT="$D/replay-output"
[[ ! -e "$OUT" ]]; mkdir "$OUT"
java -version; javac -version
python3 "$I/compile-unique.py" "$OUT/i1"
cmp "$I/runtime.sha256" "$OUT/i1/runtime.sha256"
mkdir "$OUT/i2" "$OUT/runtime"
javac --release 21 -cp "$OUT/i1/runtime" -d "$OUT/i2" "$D/src/tw/experiment/I2ChunkBoundaryActualGate.java"
python3 - "$OUT/runtime" "$D/runtime.sha256" "$OUT/i1/runtime" "$OUT/i2" <<'PY'
import sys,hashlib,shutil
from pathlib import Path
target,manifest,*src=map(Path,sys.argv[1:])
expected={};actual={}
for row in manifest.read_text().splitlines():
    sha,name=row.split(maxsplit=1)
    if name in expected:raise SystemExit('duplicate manifest row')
    expected[name]=sha
for directory in src:
    for p in directory.rglob('*.class'):
        n=p.relative_to(directory).as_posix()
        if n in actual:raise SystemExit('duplicate class')
        actual[n]=hashlib.sha256(p.read_bytes()).hexdigest()
        dst=target/n;dst.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(p,dst)
if actual!=expected:raise SystemExit('runtime mismatch')
print('UNIQUE_RUNTIME',len(actual))
PY
for mode in ea da;do for order in forward reverse;do
 java "-$mode" -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp "$OUT/runtime" tw.experiment.I2ChunkBoundaryActualGate "$order" "$OUT/$mode-$order.tsv" >"$OUT/$mode-$order.stdout"
 cmp "$D/final/ea-forward.tsv" "$OUT/$mode-$order.tsv"
 cmp "$D/final/ea-forward.stdout" "$OUT/$mode-$order.stdout"
done;done
java -ea -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp "$OUT/runtime" tw.surface.SurfaceContractGate "$ROOT/pilot-root/payload/fixtures" "$OUT/legacy-surface" >"$OUT/legacy-surface.stdout"
cmp "$D/final/legacy-surface.stdout" "$OUT/legacy-surface.stdout"
