#!/usr/bin/env bash
# Exact local bundle + separate new output. Source payload supplied in evidence;
# no old classes as compilation inputs, no external dependencies/network/git writes.
set -euo pipefail
test "$#" = 2 || { echo "usage: bash REPRODUCE-DRY-REGISTERED-BASE.sh <02d90ae exact bundle> <new isolated directory>"; exit 2; }
HERE="$(cd "$(dirname "$0")" && pwd)";B="$(realpath "$1")";D="$(realpath -m "$2")"
test ! -e "$D"
echo "a5b50c6349fc79c3a281dbc443e6d1cfbff3640c3432bc559803bd08470395cd  $B" | sha256sum -c -
mkdir "$D" "$D/logs" "$D/verify-empty" "$D/overlay-classes" "$D/empty-sourcepath" "$D/control-classes" "$D/legacy-old"
git -C "$D/verify-empty" init -q --initial-branch=main
git -C "$D/verify-empty" bundle verify "$B"
git clone -q --no-checkout "$B" "$D/checkout"
git -C "$D/checkout" checkout -q --detach 02d90ae61cdd623514692485db580074fa76ade3
test "$(git -C "$D/checkout" rev-parse HEAD)" = 02d90ae61cdd623514692485db580074fa76ade3
git -C "$D/checkout" fsck --strict --full
cmp "$HERE/exact47-source-lock.json" "$D/checkout/payload/source-lock.json"
test -z "$(git -C "$D/checkout" status --porcelain --untracked-files=all)"
cp -a "$HERE/"{authority,dry-design,dry-controls,dry-negative-compile,run-dry.py,verify-dry.py,exact-air-source-lock.json,candidate437-actual-classes.sha256,payload,overlay,oracle,reference,controls,independent-design,negative-compile,run-air.py,verify-air.py,exact-p2-source-lock.json,independent-review-controls,warm-before,verify-precision.py,verify-p2-old-classes.py,exact-warm-source-lock.json,EXACT-PRIOR-GEOGRAPHY.sha256,PRIOR-RESOURCE-TABLES.txt,run-overlay.py,verify-packets.py,verify-warm.py,verify_overlay.py,verify_overlay_negative.py,OVERLAY-SOURCE-SHA256.tsv,OVERLAY-CLASS-SHA256.tsv} "$D/"
echo "9ca421c362d6338808a4027f5c2d6d6c0b12893788c51e64c77b7ec4e3ef8e6f  $D/payload/source-lock.json" | sha256sum -c -
python -B "$D/payload/research_entry.py" verify --payload "$D/payload"
python -B -OO "$D/verify_overlay.py" source --overlay "$D/overlay" --baseline "$D/payload/src/verification" --lock "$D/OVERLAY-SOURCE-SHA256.tsv"
python -B "$D/payload/research_entry.py" build --payload "$D/payload" --out "$D/baseline-clean" --gates > "$D/logs/WARM-ALL47.stdout" 2> "$D/logs/WARM-ALL47.stderr"
grep '^RESEARCH_GATES_PASS count=47;' "$D/logs/WARM-ALL47.stdout"
echo "9be1f69673cd52270f6134c7a301c6d86ce737d90cc6e92bc78ae1d7d4c11213  $D/baseline-clean/actual-classes.sha256" | sha256sum -c -
(cd "$D/baseline-clean"; sha256sum -c "$D/EXACT-PRIOR-GEOGRAPHY.sha256") > "$D/logs/P2-PRIOR-GEOGRAPHY-28-EXACT.log"
while IFS= read -r n;do test -s "$D/baseline-clean/$n"; done < "$D/PRIOR-RESOURCE-TABLES.txt"
grep -c ': OK$' "$D/logs/P2-PRIOR-GEOGRAPHY-28-EXACT.log" | grep '^28$'
mkdir "$D/portable"
cp -a "$D/payload" "$D/portable/"
cp "$D/checkout/portable-static-negative-test.py" "$D/portable/"
python -B -OO "$D/portable/portable-static-negative-test.py" "$D/portable/payload" > "$D/logs/WARM-PORTABLE-STATIC.log"
grep 'STATIC_NEGATIVES_PASS 11' "$D/logs/WARM-PORTABLE-STATIC.log"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -cp "$D/baseline-clean/classes" -d "$D/overlay-classes" "$D/overlay/tw/geo/GoldMarineWindFunnelProbe.java" "$D/overlay/tw/geo/GoldVaporTagProbe.java"
python -B -OO "$D/verify_overlay.py" class --overlay "$D/overlay-classes" --baseline "$D/baseline-clean/classes" --lock "$D/OVERLAY-CLASS-SHA256.tsv"
python -B "$D/verify_overlay_negative.py" --source "$D/overlay" --classes "$D/overlay-classes" --base-source "$D/payload/src/verification" --base-classes "$D/baseline-clean/classes" --work "$D/negative-fixtures" > "$D/logs/WARM-OVERLAY-LOCK-NEGATIVES.log"
grep 'P3_OVERLAY_NEGATIVES_PASS 8' "$D/logs/WARM-OVERLAY-LOCK-NEGATIVES.log"
python -B "$D/run-overlay.py" warm
python -B "$D/run-overlay.py" capacity
python -B "$D/run-overlay.py" forward
python -B "$D/run-overlay.py" reverse
python -B "$D/run-overlay.py" old
cmp "$D/logs/warm-final-forward.stdout" "$D/logs/warm-final-reverse.stdout"
cmp "$D/logs/capacity-forward.stdout" "$D/logs/capacity-reverse.stdout"
cmp "$D/logs/actual-forward.stdout" "$D/logs/actual-reverse.stdout"
printf '549b045633672613427884fb4645a1861d7f31e3dc6fca733b2a5f3d256623f4  %s\ne1284a771d7e6937f0e772ffa82c5e6699ce16b201593cd440f619d194d52ff7  %s\na38bf96c3d6fcbe770afd2a5beb9e5a9c07fb99a65cbd85f15c117e12b5c59e7  %s\n' "$D/logs/warm-final-forward.stdout" "$D/logs/capacity-forward.stdout" "$D/logs/actual-forward.stdout" | sha256sum -c -
python -B -OO "$D/verify-warm.py" | tee "$D/logs/WARM-DECIMAL-ORACLE-OO.log"
python -B -OO "$D/verify-packets.py" > "$D/logs/ORIGINAL-TAG-ORACLE.log"
tail -1 "$D/logs/ORIGINAL-TAG-ORACLE.log"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -cp "$D/overlay-classes:$D/baseline-clean/classes" -d "$D/control-classes" "$D/controls/tw/geo/P3SameJvmIsolationGate.java"
java -Dfile.encoding=UTF-8 -Dline.separator=$'\n' -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp "$D/control-classes:$D/overlay-classes:$D/baseline-clean/classes" tw.geo.P3SameJvmIsolationGate "$D/payload/fixtures/s2b2e-gold-prior-overlap.tsv" > "$D/logs/P3-SAME-JVM-REGRESSION.log"
tail -1 "$D/logs/P3-SAME-JVM-REGRESSION.log"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -d "$D/legacy-old" "$D/checkout/payload/src/core/tw/core/ZonalForcing.java" "$D/controls/tw/core/LegacySaturationSweep.java" "$D/controls/tw/core/LegacySaturationControl.java"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -cp "$D/baseline-clean/classes" -d "$D/control-classes" "$D/controls/tw/core/LegacySaturationSweep.java"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -cp "$D/legacy-old" tw.core.LegacySaturationSweep > "$D/logs/legacy-sweep-old.stdout"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -cp "$D/control-classes:$D/baseline-clean/classes" tw.core.LegacySaturationSweep > "$D/logs/legacy-sweep-new.stdout"
cmp "$D/logs/legacy-sweep-old.stdout" "$D/logs/legacy-sweep-new.stdout"
printf '66e73b9fad692d91cc7f852f9d2f0b574a681294810c81effc7216f4f405a4fa  %s\n' "$D/logs/legacy-sweep-new.stdout" | sha256sum -c -
test -z "$(git -C "$D/checkout" status --porcelain --untracked-files=all)"
# Exact old research scalar replay, separate compilation only (no old classes
# passed as candidate inputs). Strict old class identity from frozen warm lock.
echo "c4911e88f438ca553204ed901f63c71516a13a59c8117e6560074fe28458113b  $D/warm-before/WarmSaturationCapacity.java" | sha256sum -c -
echo "09826d0d8c54d8d53e134ec2d61f28544589018ed44c3f4ddd71105765bd5bb6  $D/payload/src/core/tw/core/ZonalForcing.java" | sha256sum -c -
echo "787b1684876f4bf4efbe74ce1a87d9f68e89cbaf26d8943623ab6ad2d5473c7f  $D/exact-warm-source-lock.json" | sha256sum -c -
mkdir "$D/old-edge-classes" "$D/new-edge-controls"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -d "$D/old-edge-classes" "$D/payload/src/core/tw/core/ZonalForcing.java" "$D/warm-before/WarmSaturationCapacity.java" "$D"/independent-review-controls/*.java
python -B -OO "$D/verify-p2-old-classes.py" "$D/old-edge-classes" "$D/baseline-clean/classes" "$D/exact-warm-source-lock.json" > "$D/logs/P2-OLD-CLASS-ID-AND-DEBUG-MAP.log"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -cp "$D/baseline-clean/classes" -d "$D/new-edge-controls" "$D"/independent-review-controls/*.java
for n in WarmNumericEdgeGate WarmPrecisionSweep CapacityBoundaryAudit CapacityBoundSweep CodexWarmNumericAudit; do
  java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -Dfile.encoding=UTF-8 -Dline.separator=$'\n' -cp "$D/old-edge-classes" "tw.core.$n" > "$D/logs/OLD-$n.stdout" 2> "$D/logs/OLD-$n.stderr"
  java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -Dfile.encoding=UTF-8 -Dline.separator=$'\n' -cp "$D/new-edge-controls:$D/baseline-clean/classes" "tw.core.$n" > "$D/logs/NEW-$n.stdout" 2> "$D/logs/NEW-$n.stderr"
done
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -Dfile.encoding=UTF-8 -Dline.separator=$'\n' -cp "$D/baseline-clean/classes" tw.core.WarmPrecisionBoundaryGate > "$D/logs/NEW-WarmPrecisionBoundaryGate.stdout" 2> "$D/logs/NEW-WarmPrecisionBoundaryGate.stderr"
python -B -OO "$D/verify-precision.py" "$D/logs" | tee "$D/logs/P2-PRECISION-DECIMAL-OO.log"
python -B "$D/verify-precision.py" "$D/logs" > "$D/logs/P2-PRECISION-DECIMAL.log"
cmp "$D/logs/P2-PRECISION-DECIMAL.log" "$D/logs/P2-PRECISION-DECIMAL-OO.log"
grep '^S2B3B_P2_DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS' "$D/logs/P2-PRECISION-DECIMAL-OO.log"
echo "S2B3B_P2_REPRODUCTION_PASS_NUMERICAL_CONTRACT_ONLY; HOLD; ACTUAL_T_P_HUMIDITY_WIND_WATER_RAIN_UNKNOWN"
# Separate new real position scope, no thermodynamic or downstream computation.
echo "690a064aa7473f293461f32767543c259d1c8731d9ceff417973b54e7fec8afe  $D/exact-p2-source-lock.json" | sha256sum -c -
python -B "$D/run-air.py"
cmp "$D/logs/air-forward.stdout" "$D/logs/air-reverse.stdout"
printf 'f27b5307d35925c0bc66a9fd349b2f088d478ca98ac515674aa00cd6325f709e  %s\n' "$D/logs/air-forward.stdout" | sha256sum -c -
python -B -OO "$D/verify-air.py" "$D/logs/air-forward.stdout" | tee "$D/logs/AIR-INDEPENDENT-OO.log"
python -B "$D/verify-air.py" "$D/logs/air-reverse.stdout" > "$D/logs/AIR-INDEPENDENT.log"
cmp "$D/logs/AIR-INDEPENDENT-OO.log" "$D/logs/AIR-INDEPENDENT.log"
mkdir "$D/negative-output-air"
for n in FakeAirMarineEvidence RawMarineCellNotProof RawBedNotActualAir; do
  set +e
  java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -XDrawDiagnostics -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -cp "$D/baseline-clean/classes" -d "$D/negative-output-air" "$D/negative-compile/$n.java" > "$D/logs/negative-$n.stdout" 2> "$D/logs/negative-$n.stderr"
  rc=$?
  set -e
  test "$rc" = 1
  if [ "$n" = FakeAirMarineEvidence ];then grep -q 'compiler.err.report.access.*private' "$D/logs/negative-$n.stderr"
  else grep -q 'compiler.err.cant.apply.symbol.*AirReferenceScope' "$D/logs/negative-$n.stderr";fi
  echo "GENUINE_TYPE_REJECT $n" 
done
test -z "$(git -C "$D/checkout" status --porcelain --untracked-files=all)"
echo "S2B3C1_REPRODUCTION_PASS_CONDITIONAL_AIR_REFERENCE_ONLY; RESEARCH_HOLD; ALL_ACTUAL_AIR_WATER_T_P_q_RH_UNKNOWN"


# Preserve prior 433 exact classes and all 99 old source files in this new build.
echo "1c3278aafc27bd2b9aebbb18b3587668767111c1f6820b5e5d89d52cb6849d43  $D/exact-air-source-lock.json" | sha256sum -c -
python -B - "$D" <<'PY2'
import json,hashlib,sys
from pathlib import Path
d=Path(sys.argv[1]);p=d/'payload';old=json.loads((d/'exact-air-source-lock.json').read_text());new=json.loads((p/'source-lock.json').read_text())
def h(f):return hashlib.sha256(f.read_bytes()).hexdigest()
if len(old['sources'])!=99 or len(new['sources'])!=101 or len(old['expected_classes'])!=433 or len(new['expected_classes'])!=437:raise SystemExit('source/class counts')
for s in old['sources']:
 if h(p/'src'/s['role']/s['java'])!=s['sha256']:raise SystemExit('historical source drift')
for n,h0 in old['expected_classes'].items():
 if h(d/'baseline-clean/classes'/n)!=h0:raise SystemExit('historical class drift')
print('OLD99_SOURCE_AND433_CLASSES_EXACT')
PY2
cmp "$D/candidate437-actual-classes.sha256" "$D/baseline-clean/actual-classes.sha256"
cmp "$D/reference/air-c1.tsv" "$D/logs/air-forward.stdout"
python -B "$D/run-dry.py"
cmp "$D/logs/dry-forward.stdout" "$D/logs/dry-reverse.stdout"
echo "2a7127af3fbc55d8d6351974d51bcf90f32e00a2169267ec66bf8973ccf9bbc9  $D/logs/dry-forward.stdout" | sha256sum -c -
python -B "$D/verify-dry.py" "$D/logs/dry-forward.stdout" > "$D/logs/DRY-DECIMAL.log"
python -B -OO "$D/verify-dry.py" "$D/logs/dry-reverse.stdout" > "$D/logs/DRY-DECIMAL-OO.log"
cmp "$D/logs/DRY-DECIMAL.log" "$D/logs/DRY-DECIMAL-OO.log"
cat "$D/logs/DRY-DECIMAL-OO.log"
mkdir "$D/dry-red-classes" "$D/dry-negative-classes"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -cp "$D/baseline-clean/classes" -d "$D/dry-red-classes" "$D/dry-controls/LegacyDryBoundaryRed.java"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -Xmx768m -Dfile.encoding=UTF-8 -Dline.separator=$'\n' -cp "$D/dry-red-classes:$D/baseline-clean/classes" tw.geo.LegacyDryBoundaryRed > "$D/logs/DRY-UNGUARDED-RED.stdout"
cmp "$D/dry-controls/RED.stdout" "$D/logs/DRY-UNGUARDED-RED.stdout"
for n in DryRawBedNotReference DryRawRootNotReference DryCannotForgeReference DryCannotForgeResult DryResultNotWarmInput DryReferenceNotWarmInput;do
 set +e
 java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -XDrawDiagnostics -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -cp "$D/baseline-clean/classes" -d "$D/dry-negative-classes" "$D/dry-negative-compile/$n.java" > "$D/logs/negative-$n.stdout" 2> "$D/logs/negative-$n.stderr"
 rc=$?
 set -e
 test "$rc" = 1
 if [[ "$n" == DryCannotForge* ]];then grep -q 'compiler.err.report.access.*private' "$D/logs/negative-$n.stderr"
 else grep -q 'compiler.err.cant.apply.symbol' "$D/logs/negative-$n.stderr";fi
 echo "GENUINE_DRY_TYPE_REJECT $n"
done
test -z "$(git -C "$D/checkout" status --porcelain --untracked-files=all)"
echo "S2B3C2_REPRODUCTION_PASS_CONDITIONAL_DRY_REFERENCE_ONLY; RESEARCH_HOLD; ACTUAL_T_P_Q_RH_WATER_RAIN_UNKNOWN"
