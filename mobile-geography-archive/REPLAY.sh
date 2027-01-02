#!/usr/bin/env bash
# Run from repository root. Only generated binary directories below are written.
set -euo pipefail
stage="${1:-3}"
case "$stage" in 1|2|3) ;; *) exit 2;; esac
[[ ! -e pilot-root/clean ]] || { echo "Use a fresh checkout (pilot-root/clean exists)"; exit 2; }
java -version; javac -version
python3 pilot-root/payload/research_entry.py verify --payload pilot-root/payload
python3 pilot-root/payload/research_entry.py build --payload pilot-root/payload --out pilot-root/clean
CP=pilot-root/clean/classes
for n in $(seq 1 "$stage"); do
  case $n in
    1) D=phase03-open-study; G=OpenBoundaryActualGate; I=OpenBoundaryExperiment; P=OpenIndependentProbe; O=compare_probe.py;;
    2) D=phase03-condensation-study; G=WarmCondensationActualGate; I=WarmCondensationExperiment; P=CondensationIndependentProbe; O=compare_condensation.py;;
    3) D=phase03-deposition-study; G=CondensateDepositionActualGate; I=CondensateDepositionExperiment; P=DepositionIndependentProbe; O=compare_deposition.py;;
  esac
  E="$D/experiment"; R="$D/review"
  [[ ! -e "$E/classes" && ! -e "$R/classes" && ! -e "$R/candidate-classes" && ! -e "$R/replay-output" ]]
  mkdir -p "$E/classes" "$R/classes" "$R/candidate-classes" "$R/replay-output"
  javac --release 21 -cp "$CP" -d "$E/classes" "$E/src/tw/experiment/$I.java" "$E/src/tw/experiment/$G.java"
  javac --release 21 -cp "$CP" -d "$R/candidate-classes" "$E/src/tw/experiment/$I.java"
  javac --release 21 -cp "$E/classes:$CP" -d "$R/classes" "$R/src/$P.java"
  for mode in ea da; do
    for order in forward reverse; do
      java "-$mode" -cp "$E/classes:$CP" "tw.experiment.$G" "$order" > "$R/replay-output/author-$mode-$order.stdout"
      java "-$mode" -cp "$R/classes:$R/candidate-classes:$CP" "$P" "$order" > "$R/replay-output/independent-$mode-$order.stdout"
      cmp "$E/forward.stdout" "$R/replay-output/author-$mode-$order.stdout"
      cmp "$R/evidence/ea-forward.stdout" "$R/replay-output/independent-$mode-$order.stdout"
    done
  done
  python3 "$R/$O" "$R/replay-output/independent-ea-forward.stdout" "$R/replay-output"
  if [[ $n == 3 ]]; then
    javac --release 21 -cp "$E/classes:$CP" -d "$R/classes" "$R/src/DepositionTinyWitness.java"
    java -ea -cp "$R/classes:$R/candidate-classes:$CP" DepositionTinyWitness > "$R/replay-output/tiny.stdout"
    python3 "$R/audit_precision_sweep.py" "$R/replay-output/tiny.stdout" "$R/replay-output"
  fi
  CP="$E/classes:$CP"
done
