# TerraWeave A′ S2b3d.2a-OB4 暖相再平衡（研究HOLD，非可安装模组）

本包包含原OB3-R1完整归档（内嵌OB2、OB1、冻结父源码与必要夹具），独立候选overlay、设计、作者/独立试验及旧行为回归、重要失败对照和接力记录。只在规定条件下研究移液后暖相气液平衡；不是自然降雨、气候、实际水文或可玩Minecraft。原历史源码不修改，当前overlay运行时只有一份OB2共享求解机制。

读取顺序：本文件、AGENT-PROMPT.zh-CN.md、SCORECARD.json、LESSONS-AND-CAUTIONS.md、design.md、实验与独审报告。

## 复现（Linux / Temurin JDK21.0.13.1 / Python3.11+）
在全新解压本包的根目录（JAVA_HOME必须为完整JDK21）执行：
```bash
set -euo pipefail
export PATH="$JAVA_HOME/bin:$PATH"
sha256sum -c SHA256SUMS.txt
unzip -q parent/OB3-R1-complete-research.zip -d restored-ob3
unzip -q restored-ob3/parent/OB2-complete-research.zip -d restored-ob2
unzip -q restored-ob2/parent/OB1-complete-research.zip -d restored-ob1
unzip -q restored-ob1/parent/S2b3d2a-complete-source-payload.zip -d restored-parent
python3 restored-parent/payload/research_entry.py verify --payload restored-parent/payload
python3 restored-parent/payload/research_entry.py build --payload restored-parent/payload --out fresh-parent
mkdir fresh-ob1 fresh-overlay fresh-review fresh-logs
javac --release 21 -cp fresh-parent/classes -d fresh-ob1 restored-ob1/phase03-open-study/experiment/src/tw/experiment/*.java
# 禁止先编译旧OB2实现再把它加进同一个候选运行classpath；使用唯一overlay实现
javac --release 21 -cp fresh-ob1:fresh-parent/classes -d fresh-overlay \
  phase03-reequilibrium-study/experiment/src/tw/experiment/*.java \
  restored-ob2/phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationActualGate.java \
  restored-ob3/phase03-deposition-study/experiment/src/tw/experiment/*.java
javac --release 21 -cp fresh-overlay:fresh-ob1:fresh-parent/classes -d fresh-review \
  phase03-reequilibrium-study/review/src/ReequilibriumIndependentProbe.java \
  restored-ob2/phase03-condensation-study/review/src/CondensationIndependentProbe.java \
  restored-ob3/phase03-deposition-study/review/src/DepositionIndependentProbe.java \
  restored-ob3/phase03-deposition-study/review/src/DepositionTinyWitness.java
CP=fresh-overlay:fresh-ob1:fresh-parent/classes
for mode in ea da; do
  for order in forward reverse; do
    java -"$mode" -cp "$CP" tw.experiment.WarmCondensationActualGate "$order" >"fresh-logs/OB2-author-$mode-$order.stdout"
    cmp "fresh-logs/OB2-author-$mode-$order.stdout" restored-ob2/phase03-condensation-study/experiment/forward.stdout
    java -"$mode" -cp "fresh-review:$CP" CondensationIndependentProbe "$order" >"fresh-logs/OB2-review-$mode-$order.stdout"
    cmp "fresh-logs/OB2-review-$mode-$order.stdout" restored-ob2/phase03-condensation-study/review/evidence/ea-forward.stdout
    java -"$mode" -cp "$CP" tw.experiment.CondensateDepositionActualGate "$order" >"fresh-logs/OB3-author-$mode-$order.stdout"
    cmp "fresh-logs/OB3-author-$mode-$order.stdout" restored-ob3/phase03-deposition-study/experiment/forward.stdout
    java -"$mode" -cp "fresh-review:$CP" DepositionIndependentProbe "$order" >"fresh-logs/OB3-review-$mode-$order.stdout"
    cmp "fresh-logs/OB3-review-$mode-$order.stdout" restored-ob3/phase03-deposition-study/review/evidence/ea-forward.stdout
    java -"$mode" -cp "$CP" tw.experiment.WarmReequilibriumActualGate "$order" >"fresh-logs/OB4-author-$mode-$order.stdout"
    cmp "fresh-logs/OB4-author-$mode-$order.stdout" phase03-reequilibrium-study/experiment/ea-forward.stdout
    java -"$mode" -cp "fresh-review:$CP" ReequilibriumIndependentProbe "$order" >"fresh-logs/OB4-review-$mode-$order.stdout"
    cmp "fresh-logs/OB4-review-$mode-$order.stdout" phase03-reequilibrium-study/review/evidence/ea-forward.stdout
  done
done
java -ea -cp "fresh-review:$CP" DepositionTinyWitness > fresh-logs/OB3-precision.stdout
cmp fresh-logs/OB3-precision.stdout restored-ob3/phase03-deposition-study/review/evidence/tiny.run.stdout
java -ea -cp "fresh-review:$CP" ReequilibriumIndependentProbe sweep > fresh-logs/OB4-sweep.stdout
python3 phase03-reequilibrium-study/review/reequilibrium_oracle.py fresh-logs/OB4-review-ea-forward.stdout fresh-logs/OB4-oracle.json
python3 phase03-reequilibrium-study/review/reequilibrium_oracle.py fresh-logs/OB4-sweep.stdout fresh-logs/OB4-sweep-oracle.json
```
本轮实际复用了冻结父和OB1 class，重新独立编译唯一overlay、重跑有关OB2/OB3作者独审门与精度专项；全旧47/28和真实FULL、游戏及性能未重测。版本回滚：停止使用OB4 overlay，回到原OB3-R1包；既有源、地形与实际存档未改变。
