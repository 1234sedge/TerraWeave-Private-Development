#!/usr/bin/env bash
# From fixed source archive root, Java21. No old source or world writes.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/phase03-h3-study/experiment"; BASE="$ROOT/pilot-root/payload"; OUT="$D/replay-output"
[[ ! -e "$OUT" ]];mkdir "$OUT"
java -version; javac -version
python3 "$BASE/research_entry.py" verify --payload "$BASE"
python3 "$BASE/research_entry.py" build --payload "$BASE" --out "$OUT/base"
mkdir "$OUT/h3" "$OUT/runtime"
javac --release 21 -cp "$OUT/base/classes" -d "$OUT/h3" "$D/src/tw/experiment/H3AssumedRunoff.java" "$D/src/tw/experiment/H3RunoffActualGate.java"
python3 - "$OUT/runtime" "$D/runtime.sha256" "$OUT/base/classes" "$OUT/h3" <<'PY'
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
 java "-$mode" -XX:ActiveProcessorCount=2 -Xmx512m -cp "$OUT/runtime" tw.experiment.H3RunoffActualGate "$OUT/$mode-$order.tsv" "$order" >"$OUT/$mode-$order.stdout"
 cmp "$D/ea-forward.tsv" "$OUT/$mode-$order.tsv"
 cmp "$D/ea-forward.stdout" "$OUT/$mode-$order.stdout"
done;done
# Reproduce the known old H0 input for original drainage and basin gates;
# no need to publish a second copy of the large frozen prior TSV.
java -ea -XX:ActiveProcessorCount=2 -Xmx768m -cp "$OUT/runtime" tw.surface.InitialSurfaceH0Gate "$BASE/fixtures" "$OUT/h0" >"$OUT/h0.stdout"
printf '%s  %s\n' ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650 "$OUT/h0/actual-h0-research.tsv" | sha256sum -c -
mkdir "$OUT/legacy"
java -ea -XX:ActiveProcessorCount=2 -Xmx768m -cp "$OUT/runtime" tw.hydro.SurfaceDrainageGate "$OUT/h0/actual-h0-research.tsv" "$OUT/legacy/drainage" >"$OUT/drainage.stdout"
cmp "$D/legacy/drainage.stdout" "$OUT/drainage.stdout"
java -ea -XX:ActiveProcessorCount=2 -Xmx768m -cp "$OUT/runtime" tw.hydro.BasinStorageGate "$OUT/h0/actual-h0-research.tsv" "$OUT/legacy/basin" >"$OUT/basin.stdout"
cmp "$D/legacy/basin.stdout" "$OUT/basin.stdout"
python3 - "$D/legacy/exact-outputs.tsv" "$OUT/legacy" <<'PY'
from pathlib import Path
import hashlib,sys
expected,root=map(Path,sys.argv[1:])
rows=expected.read_text().splitlines()
assert len(rows)==7
for row in rows:
    h,p=row.split('\t')
    assert hashlib.sha256((root/p).read_bytes()).hexdigest()==h,p
print('OLD_DRAINAGE_BASIN_7_OUTPUTS_EXACT')
PY
echo 'H3_REPLAY_PASS model-assumed finite volume only, no actual water'
