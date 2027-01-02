#!/usr/bin/env bash
# Execute from root checkout, Java21 Temurin 21.0.13.1 preferred.
# No original source/class directories modified: all rebuild output is isolated.
set -euo pipefail
ROOT="$(pwd)"
OUT="$ROOT/mobile-geography-archive/ob4-replay-output"
[[ ! -e "$OUT" ]] || { echo "Use fresh output directory: $OUT already exists"; exit 2; }
mkdir -p "$OUT"
java -version
javac -version
python3 pilot-root/payload/research_entry.py verify --payload pilot-root/payload
python3 pilot-root/payload/research_entry.py build --payload pilot-root/payload --out "$OUT/core"
mkdir -p "$OUT/ob1" "$OUT/candidate" "$OUT/review"
O1=phase03-open-study/experiment
O2=phase03-condensation-study/experiment
O3=phase03-deposition-study/experiment
O4=phase03-reequilibrium-study/experiment
R=phase03-reequilibrium-study/review
javac --release 21 -cp "$OUT/core/classes" -d "$OUT/ob1" "$O1/src/tw/experiment/OpenBoundaryExperiment.java"
BASE="$OUT/ob1:$OUT/core/classes"
javac --release 21 -cp "$BASE" -d "$OUT/candidate" \
 "$O4/src/tw/experiment/WarmCondensationExperiment.java" \
 "$O2/src/tw/experiment/WarmCondensationActualGate.java" \
 "$O3/src/tw/experiment/CondensateDepositionExperiment.java" \
 "$O3/src/tw/experiment/CondensateDepositionActualGate.java" \
 "$O4/src/tw/experiment/WarmReequilibriumExperiment.java" \
 "$O4/src/tw/experiment/WarmReequilibriumActualGate.java"
(cd "$OUT/candidate" && sha256sum -c "$ROOT/$O4/classes.sha256")
CP="$OUT/candidate:$BASE"
javac --release 21 -cp "$CP" -d "$OUT/review" \
 phase03-condensation-study/review/src/CondensationIndependentProbe.java \
 phase03-deposition-study/review/src/DepositionIndependentProbe.java \
 phase03-deposition-study/review/src/DepositionTinyWitness.java \
 "$R/src/ReequilibriumIndependentProbe.java" \
 "$R/src/WarmKernelIndependentProbe.java"
# No old OB2/OB3 classes, only new candidate and frozen OB1/core.
REVIEW_CP="$OUT/review:$CP"
for mode in ea da; do
 for direction in forward reverse; do
  for item in OB2-author OB2-independent OB3-author OB3-independent OB4-author OB4-independent; do
   case "$item" in
    OB2-author) G=tw.experiment.WarmCondensationActualGate; W="$O2/forward.stdout"; C="$CP";;
    OB2-independent) G=CondensationIndependentProbe; W=phase03-condensation-study/review/evidence/ea-forward.stdout; C="$REVIEW_CP";;
    OB3-author) G=tw.experiment.CondensateDepositionActualGate; W="$O3/forward.stdout"; C="$CP";;
    OB3-independent) G=DepositionIndependentProbe; W=phase03-deposition-study/review/evidence/ea-forward.stdout; C="$REVIEW_CP";;
    OB4-author) G=tw.experiment.WarmReequilibriumActualGate; W="$O4/ea-forward.stdout"; C="$CP";;
    OB4-independent) G=ReequilibriumIndependentProbe; W="$R/evidence/ea-forward.stdout"; C="$REVIEW_CP";;
   esac
   log="$OUT/$item-$mode-$direction.stdout"
   java "-$mode" -cp "$C" "$G" "$direction" > "$log"
   cmp "$W" "$log"
   printf 'REPLAY_MATCH %s %s %s\n' "$item" "$mode" "$direction"
  done
 done
done
java -ea -cp "$REVIEW_CP" DepositionTinyWitness > "$OUT/OB3-tiny.stdout"
cmp phase03-deposition-study/review/evidence/tiny.run.stdout "$OUT/OB3-tiny.stdout"
java -ea -cp "$REVIEW_CP" ReequilibriumIndependentProbe sweep > "$OUT/OB4-sweep.stdout"
cmp "$R/evidence/initial-sweep.stdout" "$OUT/OB4-sweep.stdout"
java -ea -cp "$REVIEW_CP" tw.experiment.WarmKernelIndependentProbe > "$OUT/OB4-synthetic.stdout"
cmp "$R/evidence/synthetic-kernel.stdout" "$OUT/OB4-synthetic.stdout"
python3 "$R/reequilibrium_oracle.py" "$OUT/OB4-independent-ea-forward.stdout" "$OUT/OB4-oracle.json"
python3 "$R/reequilibrium_oracle.py" "$OUT/OB4-sweep.stdout" "$OUT/OB4-sweep-oracle.json"
python3 "$O4/realized-phase-audit.py" "$OUT/OB4-author-ea-forward.stdout"
echo 'OB4_REPLAY_OK (conditional research only)'
