#!/usr/bin/env bash
set -euo pipefail
test "$#" = 2 || { echo "usage: bash REPRODUCE-DRY-TOOL.sh <exact02d90ae bundle> <new isolated directory>"; exit 2; }
HERE="$(cd "$(dirname "$0")" && pwd)"; B="$(realpath "$1")"; D="$(realpath -m "$2")"
test ! -e "$D"
bash "$HERE/REPRODUCE-DRY.sh" "$B" "$D"
mkdir "$D/tool-only" "$D/tool-only/classes"
cp -a "$HERE/dry-tool-controls" "$D/tool-only/"
C="$D/baseline-clean/classes"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -m jdk.compiler/com.sun.tools.javac.Main -source 21 -target 21 -encoding UTF-8 -implicit:none -sourcepath "$D/empty-sourcepath" -cp "$C" -d "$D/tool-only/classes" "$D/tool-only/dry-tool-controls/DrySubnormalHeightProbe.java"
java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -Xmx768m -Dfile.encoding=UTF-8 -Dline.separator=$'\n' -cp "$D/tool-only/classes:$C" tw.climate.DrySubnormalHeightProbe > "$D/tool-only/genuine-three.stdout" 2> "$D/tool-only/genuine-three.stderr"
cat "$D/logs/dry-forward.stdout" "$D/tool-only/genuine-three.stdout" > "$D/tool-only/extended-real.stdout"
echo "2404cf32fbbb1ec9a2523e3fa64b7875aa66cb2d136a21ee376db83fbc21d5ff  $D/tool-only/extended-real.stdout" | sha256sum -c -
cp "$D/tool-only/dry-tool-controls/verify-dry-before.py" "$D/verify-dry-before.py"
set +e
python -B "$D/verify-dry-before.py" "$D/tool-only/extended-real.stdout" > "$D/tool-only/OLD-VERIFIER-RED.stdout" 2> "$D/tool-only/OLD-VERIFIER-RED.stderr"
rc=$?
set -e
test "$rc" = 1
grep -F "ValueError: invalid hexadecimal floating-point string" "$D/tool-only/OLD-VERIFIER-RED.stderr"
python -B -OO "$D/tool-only/dry-tool-controls/verify-tool-mutations.py" "$D/verify-dry.py" "$D/logs/dry-forward.stdout" "$D/tool-only/genuine-three.stdout" "$D/tool-only/mutations" > "$D/tool-only/TOOL-MUTATIONS.log"
cat "$D/tool-only/TOOL-MUTATIONS.log"
cmp "$D/tool-only/mutations/old-normal.log" "$D/logs/DRY-DECIMAL.log"
cmp "$D/tool-only/mutations/old-OO.log" "$D/logs/DRY-DECIMAL-OO.log"
echo "S2B3C2A_REPRODUCTION_PASS_TOOL_ONLY; LOCKED_SOURCE_CLASS_AND_OLD_ACTUAL_UNCHANGED; RESEARCH_HOLD"
