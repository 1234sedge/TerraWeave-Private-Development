#!/usr/bin/env bash
# Run from any directory with an exact fixed, locally available checkout.
# No network, writes only under a fresh explicitly supplied output directory.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
[[ $# == 2 ]] || { echo 'usage: bash run.sh /path/to/frozen-checkout /path/to/new-output' >&2; exit 2; }
BASE="$(realpath "$1")"
OUT="$(realpath -m "$2")"
[[ "$BASE" != "$OUT" && "$OUT" != "$BASE/"* && "$BASE" != "$OUT/"* ]] || { echo 'output must be isolated from frozen checkout' >&2; exit 2; }
[[ ! -e "$OUT" ]] || { echo 'fresh output directory required' >&2; exit 2; }
[[ "$(git -C "$BASE" rev-parse HEAD)" == '6618dd4fe242617b7a76853925d4ec779fb42d2c' ]]
git -C "$BASE" diff --exit-code HEAD --
[[ "$(sha256sum "$BASE/pilot-root/payload/source-lock.json" | cut -d' ' -f1)" == 'b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3' ]]
(cd "$ROOT" && sha256sum -c JAVA-SHA256SUMS)
mkdir -p "$OUT"/{evidence,ob1,ob4,h1,empty-sourcepath}
run(){
 local label="$1";shift
 printf '%q ' "$@" >"$OUT/evidence/$label.command"; printf '\n' >>"$OUT/evidence/$label.command"
 local status=0
 "$@" >"$OUT/evidence/$label.log" 2>&1 || status=$?
 printf '%s\n' "$status" >"$OUT/evidence/$label.exit"
 [[ "$status" == 0 ]] || { cat "$OUT/evidence/$label.log" >&2; return "$status"; }
}
run java-version java -version
java --list-modules | grep -q '^jdk.compiler@21'
run frozen-verify python3 "$BASE/pilot-root/payload/research_entry.py" verify --payload "$BASE/pilot-root/payload"
run frozen-build python3 "$BASE/pilot-root/payload/research_entry.py" build --payload "$BASE/pilot-root/payload" --out "$OUT/core"
JAV=(java -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$OUT/empty-sourcepath")
run ob1-compile "${JAV[@]}" -cp "$OUT/core/classes" -d "$OUT/ob1" "$BASE/phase03-open-study/experiment/src/tw/experiment/OpenBoundaryExperiment.java"
run ob4-compile "${JAV[@]}" -cp "$OUT/ob1:$OUT/core/classes" -d "$OUT/ob4" \
 "$BASE/phase03-reequilibrium-study/experiment/src/tw/experiment/WarmCondensationExperiment.java" \
 "$BASE/phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationActualGate.java" \
 "$BASE/phase03-deposition-study/experiment/src/tw/experiment/"*.java \
 "$BASE/phase03-reequilibrium-study/experiment/src/tw/experiment/WarmReequilibriumExperiment.java" \
 "$BASE/phase03-reequilibrium-study/experiment/src/tw/experiment/WarmReequilibriumActualGate.java"
# Strict set verification: sha256sum -c alone would miss extra class entries.
run ob4-class-set python3 - "$OUT/ob4" "$BASE/phase03-reequilibrium-study/experiment/classes.sha256" <<'PY'
from pathlib import Path
import hashlib,sys
root=Path(sys.argv[1])
expected={}
for line in Path(sys.argv[2]).read_text().splitlines():
    digest,name=line.split(maxsplit=1)
    name=name.removeprefix("./")
    if name in expected: raise SystemExit("duplicate class manifest")
    expected[name]=digest
actual={p.relative_to(root).as_posix():hashlib.sha256(p.read_bytes()).hexdigest() for p in root.rglob("*.class")}
if expected!=actual: raise SystemExit(f"OB4 class set mismatch extras={actual.keys()-expected.keys()} missing={expected.keys()-actual.keys()}")
print(f"OB4 exact class set and content: {len(actual)}")
PY
CP="$OUT/ob4:$OUT/ob1:$OUT/core/classes"
run h1-compile "${JAV[@]}" -cp "$CP" -d "$OUT/h1" "$ROOT/src/tw/experiment/H1DepositView.java" "$ROOT/tests/tw/experiment/H1DepositGate.java"
HCP="$OUT/h1:$CP"
for mode in ea da; do
 for order in forward reverse; do
   run "h1-$mode-$order" java "-$mode" -cp "$HCP" tw.experiment.H1DepositGate "$order"
   cmp "$OUT/evidence/h1-ea-forward.log" "$OUT/evidence/h1-$mode-$order.log"
 done
done
# Single GOLD performance probe only; not an actual server benchmark.
run perf python3 - "$HCP" <<'PY'
import subprocess,time,resource,sys
start=time.monotonic()
p=subprocess.run(["java","-ea","-cp",sys.argv[1],"tw.experiment.H1DepositGate","perf"],check=True)
r=resource.getrusage(resource.RUSAGE_CHILDREN)
print(f"GOLD_ONLY elapsed_s={time.monotonic()-start:.6f} user_s={r.ru_utime} sys_s={r.ru_stime} max_rss_kib={r.ru_maxrss} exit={p.returncode}")
PY
# Recheck original tree, no source changes, and output class identity.
git -C "$BASE" diff --exit-code HEAD --
(cd "$OUT/h1" && find . -name '*.class' -type f -print0 | sort -z | xargs -0 sha256sum) >"$OUT/evidence/h1-class.sha256"
(cd "$OUT/evidence" && find . -maxdepth 1 -type f ! -name SHA256SUMS -print0 | sort -z | xargs -0 sha256sum) >"$OUT/evidence/SHA256SUMS"
echo "H1 isolated replay PASS; no game water, no integration claim"
