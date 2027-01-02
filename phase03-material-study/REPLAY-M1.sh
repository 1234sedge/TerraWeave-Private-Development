#!/usr/bin/env bash
set -euo pipefail
# Run in extracted full I2+M1 delivery root; one fresh build, no Minecraft.
D="$PWD/phase03-material-study"; I="$PWD/phase03-integration-study/experiment"; C="$PWD/phase03-chunk-contract-study/experiment"; OUT="$D/replay-output"
[[ ! -e "$OUT" ]]; mkdir "$OUT"
java -version; javac -version
python3 "$I/compile-unique.py" "$OUT/i1"
cmp "$I/runtime.sha256" "$OUT/i1/runtime.sha256"
mkdir "$OUT/runtime" "$OUT/i2" "$OUT/m1"
cp -a "$OUT/i1/runtime/." "$OUT/runtime/"
javac --release 21 -cp "$OUT/runtime" -d "$OUT/i2" "$C/src/tw/experiment/I2ChunkBoundaryActualGate.java"
javac --release 21 -cp "$OUT/runtime:$OUT/i2" -d "$OUT/m1" "$D/experiment/src/tw/experiment/M1MaterialAuthorityActualGate.java"
python3 - "$OUT/runtime" "$C/runtime.sha256" "$D/experiment/runtime.sha256" "$OUT/i2" "$OUT/m1" <<'PY'
import sys,hashlib,shutil
from pathlib import Path
target,i2manifest,m1manifest,*extras=map(Path,sys.argv[1:])
def check(manifest):
    out=''.join(f'{hashlib.sha256(p.read_bytes()).hexdigest()}  {p.relative_to(target).as_posix()}\n' for p in sorted(target.rglob('*.class')))
    assert out==manifest.read_text(),manifest
for source,manifest in zip(extras,[i2manifest,m1manifest]):
    for p in source.rglob('*.class'):
        q=target/p.relative_to(source)
        assert not q.exists(),q
        q.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(p,q)
    check(manifest)
print('UNIQUE_CLASSES',len(list(target.rglob('*.class'))))
PY
for m in ea da; do for o in forward reverse; do
 java "-$m" -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp "$OUT/runtime" tw.experiment.M1MaterialAuthorityActualGate "$o" "$C/final/ea-forward.tsv" "$OUT/$m-$o.tsv" > "$OUT/$m-$o.stdout"
 cmp "$D/experiment/final/ea-forward.tsv" "$OUT/$m-$o.tsv"
 cmp "$D/experiment/final/ea-forward.stdout" "$OUT/$m-$o.stdout"
done;done
