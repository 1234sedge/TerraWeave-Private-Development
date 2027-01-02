#!/usr/bin/env bash
# Use output of run-offline.sh or run.sh; verifies independently authored gates.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")" && pwd)"
[[ $# == 2 ]] || { echo 'usage: bash run-independent.sh /path/to/completed-build /path/to/fresh-review-output' >&2; exit 2; }
B="$(realpath "$1")"
O="$(realpath -m "$2")"
[[ ! -e "$O" && "$O" != "$B" && "$O" != "$B/"* ]] || { echo 'fresh distinct review output required' >&2; exit 2; }
mkdir -p "$O"/{classes,empty-sourcepath}
CP="$B/h1:$B/ob4:$B/ob1:$B/core/classes"
JAVA=(java -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$O/empty-sourcepath")
"${JAVA[@]}" -cp "$CP" -d "$O/classes" "$ROOT/evidence/reviewer/H1IndependentGate.java" "$ROOT/evidence/reviewer/H1ParentWitness.java"
for mode in ea da; do
  for order in forward reverse; do
    java "-$mode" -cp "$O/classes:$CP" H1IndependentGate "$order" > "$O/h1-$mode-$order.stdout"
    cmp "$ROOT/evidence/reviewer/h1-r2-$mode-$order.stdout" "$O/h1-$mode-$order.stdout"
    java "-$mode" -cp "$O/classes:$CP" H1ParentWitness "$order" > "$O/witness-$mode-$order.stdout"
    cmp "$ROOT/evidence/reviewer/witness-$mode-$order.stdout" "$O/witness-$mode-$order.stdout"
  done
done
printf 'INDEPENDENT_REPLAY_OK\n'
