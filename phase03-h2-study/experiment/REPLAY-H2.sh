#!/usr/bin/env bash
# Run from archived root with fixed Java21 and source artifacts. No old writes.
set -euo pipefail
ROOT="$(pwd)"; D="$ROOT/phase03-h2-study/experiment"
H="$ROOT/computer-h1-archive"; [[ -d "$H" ]] || H="$ROOT/phase03-h2-study/h1-fixed/computer-h1-archive"
OUT="$D/replay-output"; BASE="$ROOT/pilot-root/payload"
[[ ! -e "$OUT" ]]; mkdir "$OUT"
printf '%s  %s\n' b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3 "$BASE/source-lock.json" | sha256sum -c -
(cd "$H" && sha256sum -c JAVA-SHA256SUMS)
java -version; javac -version
python3 "$BASE/research_entry.py" verify --payload "$BASE"
python3 "$BASE/research_entry.py" build --payload "$BASE" --out "$OUT/base"
mkdir "$OUT/ob1" "$OUT/ob4" "$OUT/h1" "$OUT/h2" "$OUT/empty-sourcepath" "$OUT/parent-runtime" "$OUT/runtime"
JAV=(java -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$OUT/empty-sourcepath")
"${JAV[@]}" -cp "$OUT/base/classes" -d "$OUT/ob1" "$ROOT/phase03-open-study/experiment/src/tw/experiment/OpenBoundaryExperiment.java"
"${JAV[@]}" -cp "$OUT/ob1:$OUT/base/classes" -d "$OUT/ob4" \
 "$ROOT/phase03-reequilibrium-study/experiment/src/tw/experiment/WarmCondensationExperiment.java" \
 "$ROOT/phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationActualGate.java" \
 "$ROOT/phase03-deposition-study/experiment/src/tw/experiment/"*.java \
 "$ROOT/phase03-reequilibrium-study/experiment/src/tw/experiment/WarmReequilibriumExperiment.java" \
 "$ROOT/phase03-reequilibrium-study/experiment/src/tw/experiment/WarmReequilibriumActualGate.java"
"${JAV[@]}" -cp "$OUT/ob4:$OUT/ob1:$OUT/base/classes" -d "$OUT/h1" "$H/src/tw/experiment/H1DepositView.java" "$H/tests/tw/experiment/H1DepositGate.java"
# Reject an extra/shadow class, not just missing hash.
python3 - "$OUT/parent-runtime" "$D/parent-runtime.sha256" "$OUT/base/classes" "$OUT/ob1" "$OUT/ob4" "$OUT/h1" <<'PY'
from pathlib import Path
import hashlib,sys,shutil
dest,manifest,*sources=map(Path,sys.argv[1:]);expected={};actual={}
for row in manifest.read_text().splitlines():
    sha,name=row.split(maxsplit=1)
    if name in expected:raise SystemExit('duplicate manifest entry')
    expected[name]=sha
for root in sources:
    for f in root.rglob('*.class'):
        name=f.relative_to(root).as_posix()
        if name in actual:raise SystemExit('duplicate class '+name)
        actual[name]=hashlib.sha256(f.read_bytes()).hexdigest()
        target=dest/name;target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(f,target)
if actual!=expected:raise SystemExit('parent class set/content mismatch')
print('PARENT_CLASSES_EXACT',len(actual))
PY
javac --release 21 -cp "$OUT/parent-runtime" -d "$OUT/h2" "$D/src/tw/experiment/H2SurfaceEscrow.java" "$D/src/tw/experiment/H2SurfaceEscrowGate.java"
python3 - "$OUT/runtime" "$D/runtime.sha256" "$OUT/parent-runtime" "$OUT/h2" <<'PY'
from pathlib import Path
import hashlib,sys,shutil
dest,manifest,*sources=map(Path,sys.argv[1:]);expected={};actual={}
for row in manifest.read_text().splitlines():
    sha,name=row.split(maxsplit=1)
    if name in expected:raise SystemExit('duplicate manifest entry')
    expected[name]=sha
for root in sources:
    for f in root.rglob('*.class'):
        name=f.relative_to(root).as_posix()
        if name in actual:raise SystemExit('duplicate class '+name)
        actual[name]=hashlib.sha256(f.read_bytes()).hexdigest()
        target=dest/name;target.parent.mkdir(parents=True,exist_ok=True);shutil.copyfile(f,target)
if actual!=expected:raise SystemExit('runtime class set/content mismatch')
print('UNIQUE_RUNTIME',len(actual))
PY
for mode in ea da;do for order in forward reverse;do
 java "-$mode" -XX:ActiveProcessorCount=2 -Xmx512m -cp "$OUT/runtime" tw.experiment.H2SurfaceEscrowGate "$order" >"$OUT/h2-$mode-$order.stdout"
 cmp "$D/ea-forward.stdout" "$OUT/h2-$mode-$order.stdout"
 java "-$mode" -XX:ActiveProcessorCount=2 -Xmx512m -cp "$OUT/runtime" tw.experiment.H1DepositGate "$order" >"$OUT/h1-$mode-$order.stdout"
 cmp "$H/evidence/author/replay-actual/h1-$mode-$order.log" "$OUT/h1-$mode-$order.stdout"
done;done
java -ea -cp "$OUT/runtime" tw.experiment.CondensateDepositionActualGate forward >"$OUT/OB3.stdout"
printf '%s  %s\n' 4d463f7e5d9334438b3cb75aa3d8ff4c83af73d215e38a01a0b2c37a679294cb "$OUT/OB3.stdout" | sha256sum -c -
java -ea -cp "$OUT/runtime" tw.experiment.WarmReequilibriumActualGate forward >"$OUT/OB4.stdout"
printf '%s  %s\n' 3e9bb6d3cbf712135f135d989c238cb29bffe60d08869062d70dcbbdfdacd6da "$OUT/OB4.stdout" | sha256sum -c -
echo 'H2_REPLAY_PASS conditional same-instance escrow only'
