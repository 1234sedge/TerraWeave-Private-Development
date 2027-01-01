#!/usr/bin/env bash
# Tool-only independent source and discrete availability audit; locked Java
# remains the exact S2b3c.2.1 101 sources/43 fixtures/437 classes.
set -euo pipefail
test "$#" = 2 || { echo "usage: bash REPRODUCE-DRY-UNIFIED.sh <exact02d90ae bundle> <new isolated directory>"; exit 2; }
HERE="$(cd "$(dirname "$0")" && pwd)";B="$(realpath "$1")";D="$(realpath -m "$2")"
test ! -e "$D"
bash "$HERE/REPRODUCE-DRY-REGISTERED-BASE.sh" "$B" "$D"
mkdir "$D/unified-tool" "$D/unified-tool/classes"
cp -a "$HERE/unified-controls" "$D/unified-tool/"
C="$D/baseline-clean/classes"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -cp "$C" -d "$D/unified-tool/classes" "$HERE/dry-tool-controls/DrySubnormalHeightProbe.java" "$D/unified-tool/unified-controls/AdjacentNormalBoundary.java"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -Xmx768m -Dfile.encoding=UTF-8 -Dline.separator=$'\n' -cp "$D/unified-tool/classes:$C" tw.climate.DrySubnormalHeightProbe > "$D/unified-tool/real-three.stdout" 2> "$D/unified-tool/real-three.stderr"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -Xmx768m -Dfile.encoding=UTF-8 -Dline.separator=$'\n' -cp "$D/unified-tool/classes:$C" tw.audit.AdjacentNormalBoundary > "$D/unified-tool/real-six.stdout" 2> "$D/unified-tool/real-six.stderr"
cmp "$D/unified-tool/real-three.stdout" "$D/unified-tool/unified-controls/three-actual.stdout"
cmp "$D/unified-tool/real-six.stdout" "$D/unified-tool/unified-controls/independent-six-actual.stdout"
cmp "$D/logs/dry-forward.stdout" "$D/unified-tool/unified-controls/base-actual.stdout"
python -B "$D/authority/generate-registration.py" "$D/unified-tool/unified-controls/base-actual.stdout" "$D/unified-tool/unified-controls/three-actual.stdout" "$D/unified-tool/unified-controls/independent-six-actual.stdout" "$D/unified-tool/derived-projection"
for n in base three six;do cmp "$D/authority/$n-source.tsv" "$D/unified-tool/derived-projection/$n-source.tsv";done
# Demonstrate actual old .2.1 false positives on freshly generated same-source data.
cp "$D/unified-tool/unified-controls/verify-dry-21-before.py" "$D/verify-dry-21-before.py"
python -B - "$D" <<'PY'
from pathlib import Path
import sys
d=Path(sys.argv[1]);q=d/'unified-tool';base=(d/'logs/dry-forward.stdout').read_bytes();three=(q/'real-three.stdout').read_bytes()
six=[x.split('\t') for x in (q/'real-six.stdout').read_text().splitlines()]
for name,changes in [('forged-normal-height',{24:'0x1.0p-1022'}),('forged-world-identity',{2:'wrong-world-identity'}),('forged-seed',{3:'42'})]:
 rs=[r.copy() for r in six]
 for k,v in changes.items():rs[0][k]=v
 (q/('RED-'+name+'.raw')).write_bytes(base+three+(''.join('\t'.join(r)+'\n' for r in rs)).encode())
PY
for n in forged-normal-height forged-world-identity forged-seed;do
 python -B -OO "$D/verify-dry-21-before.py" "$D/unified-tool/RED-$n.raw" > "$D/unified-tool/RED-$n.stdout" 2> "$D/unified-tool/RED-$n.stderr"
 grep -q 'S2B3C2_DECIMAL100_BOTH_CONSTANT_CONTRACTS_PASS' "$D/unified-tool/RED-$n.stdout"
 set +e
 python -B -OO "$D/verify-dry.py" --authority tool22 "$D/unified-tool/RED-$n.raw" > "$D/unified-tool/FIX-$n.stdout" 2> "$D/unified-tool/FIX-$n.stderr";rc=$?
 set -e
 test "$rc" = 1
 if [ "$n" = forged-normal-height ];then grep 'DRY_DECIMAL_REJECT discrete height availability' "$D/unified-tool/FIX-$n.stderr"
 else grep 'DRY_DECIMAL_REJECT registered source identity/scope mismatch' "$D/unified-tool/FIX-$n.stderr";fi
done
python -B -OO "$D/unified-tool/unified-controls/verify-unified-mutations.py" "$D/verify-dry.py" "$D/logs/dry-forward.stdout" "$D/unified-tool/real-three.stdout" "$D/unified-tool/real-six.stdout" "$D/unified-tool/mutations" > "$D/unified-tool/UNIFIED-MUTATIONS.log"
cat "$D/unified-tool/UNIFIED-MUTATIONS.log"
cmp "$D/unified-tool/mutations/positive-normal-old.log" "$D/logs/DRY-DECIMAL.log"
cmp "$D/unified-tool/mutations/positive-OO-old.log" "$D/logs/DRY-DECIMAL-OO.log"
echo "S2B3C22_REPRODUCTION_PASS_REGISTERED_SOURCE_AND_DISCRETE_TOOL_ONLY; LOCKED_JAVA_UNCHANGED; RESEARCH_HOLD"
