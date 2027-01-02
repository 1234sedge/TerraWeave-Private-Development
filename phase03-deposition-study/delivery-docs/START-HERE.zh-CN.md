# TerraWeave A′ S2b3d.2a-OB3 有限凝结液转移研究（HOLD，非安装模组）

包内包含完整原 OB2（内嵌 OB1 与真实父源码/夹具/构建工具），新 OB3 隔离源码、作者试验、独立高精度验收、原始失败对照及交接文档。原核心、生成规则、H0水权威不变。**条件人工接收仓，不是自然降雨或实际水文模拟。**

阅读顺序：本文件 → NEXT_AGENT_PROMPT.zh-CN.md → SCORECARD.json → LESSONS-AND-CAUTIONS.md → `phase03-deposition-study/design.md`（初始设计，返修精度条款见独审和接力）→ 作者及独审记录。

## 独立复现（Linux / Java 21 / Python 3.11+）
在本包全新解压根目录（JAVA_HOME指向完整JDK21），执行：
```bash
set -euo pipefail
export PATH="$JAVA_HOME/bin:$PATH"
sha256sum -c SHA256SUMS.txt
mkdir fresh-replay
unzip -q parent/OB2-complete-research.zip -d fresh-replay
cp -r phase03-deposition-study fresh-replay/
cd fresh-replay
unzip -q parent/OB1-complete-research.zip -d restored-ob1
unzip -q restored-ob1/parent/S2b3d2a-complete-source-payload.zip -d restored-parent
python3 restored-parent/payload/research_entry.py verify --payload restored-parent/payload
python3 restored-parent/payload/research_entry.py build --payload restored-parent/payload --out fresh-parent-build
mkdir fresh-ob1 fresh-ob2 fresh-ob3 fresh-review fresh-logs
javac --release 21 -cp fresh-parent-build/classes -d fresh-ob1 restored-ob1/phase03-open-study/experiment/src/tw/experiment/*.java
javac --release 21 -cp fresh-ob1:fresh-parent-build/classes -d fresh-ob2 phase03-condensation-study/experiment/src/tw/experiment/*.java
javac --release 21 -cp fresh-ob2:fresh-ob1:fresh-parent-build/classes -d fresh-ob3 phase03-deposition-study/experiment/src/tw/experiment/*.java
javac --release 21 -cp fresh-ob3:fresh-ob2:fresh-ob1:fresh-parent-build/classes -d fresh-review phase03-deposition-study/review/src/*.java
for mode in ea da; do
  for order in forward reverse; do
    java -"$mode" -cp fresh-ob3:fresh-ob2:fresh-ob1:fresh-parent-build/classes tw.experiment.CondensateDepositionActualGate "$order" > "fresh-logs/author-$mode-$order.stdout"
    java -"$mode" -cp fresh-review:fresh-ob3:fresh-ob2:fresh-ob1:fresh-parent-build/classes DepositionIndependentProbe "$order" > "fresh-logs/review-$mode-$order.stdout"
  done
done
python3 phase03-deposition-study/review/compare_deposition.py fresh-logs/review-ea-forward.stdout fresh-logs
java -ea -cp fresh-review:fresh-ob3:fresh-ob2:fresh-ob1:fresh-parent-build/classes DepositionTinyWitness > fresh-logs/tiny.stdout
python3 phase03-deposition-study/review/audit_precision_sweep.py fresh-logs/tiny.stdout fresh-logs
sha256sum fresh-logs/*.stdout
```
上面重新编译路径是独立复现方法。本轮实际复用已锁定父与OB1/OB2编译产物，重新核验源锁和必要父门，作者/独审独立编译OB3；全旧47/28门为历史证据，未执行真实Minecraft、存档、NBT、性能或视觉验收。原失败源位于 `failed-tiny-v1` 和 `failed-candidate-255eee`，不可误作为最终源编译。回滚只需停止使用隔离OB3，恢复包内原OB2。
