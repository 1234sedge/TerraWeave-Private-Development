# TerraWeave A′ S2b3d.2a-OB2 暖相凝结研究源码与验收包（HOLD，非安装模组）

在隔离研究中给实际H0 canonical/合法OB1气柱施加一次有限冷却参考焓Q，联合求温度、水汽及悬浮液水的暖相平衡。包含完整父OB1包（内含冻结105源码、43fixture及构建工具）、OB2新增隔离源、作者测试、独立复测、原始证据和接力记录。不是正式气候、真实降水、Minecraft可玩JAR。

顺序：本文件、NEXT_AGENT_PROMPT、SCORECARD、LESSONS；`phase03-condensation-study/root/TASK.zh-CN.md`、`phase03-condensation-study/design.md`、`experiment`、`review`。旧OB1包保留完整原字节，原锁及现有源码不动。

## 复现（Linux Temurin JDK21.0.13.1，Python3.11+）
解压整个包到全新目录，在包根使用：
```bash
set -euo pipefail
export PATH="$JAVA_HOME/bin:$PATH"
sha256sum -c SHA256SUMS.txt
unzip -q parent/OB1-complete-research.zip -d restored-ob1
unzip -q restored-ob1/parent/S2b3d2a-complete-source-payload.zip -d restored-parent
python3 restored-parent/payload/research_entry.py verify --payload restored-parent/payload
python3 restored-parent/payload/research_entry.py build --payload restored-parent/payload --out fresh-parent-build
mkdir fresh-ob1-build fresh-ob2-build fresh-ob2-review fresh-ob2-logs
javac --release 21 -cp fresh-parent-build/classes -d fresh-ob1-build restored-ob1/phase03-open-study/experiment/src/tw/experiment/OpenBoundaryExperiment.java restored-ob1/phase03-open-study/experiment/src/tw/experiment/OpenBoundaryActualGate.java
javac --release 21 -cp fresh-ob1-build:fresh-parent-build/classes -d fresh-ob2-build phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationExperiment.java phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationActualGate.java
javac --release 21 -cp fresh-ob2-build:fresh-ob1-build:fresh-parent-build/classes -d fresh-ob2-review phase03-condensation-study/review/src/CondensationIndependentProbe.java
for mode in ea da; do
 for order in forward reverse; do
    java -"$mode" -cp fresh-ob2-build:fresh-ob1-build:fresh-parent-build/classes tw.experiment.WarmCondensationActualGate "$order" > "fresh-ob2-logs/author-$mode-$order.stdout"
    java -"$mode" -cp fresh-ob2-review:fresh-ob2-build:fresh-ob1-build:fresh-parent-build/classes CondensationIndependentProbe "$order" > "fresh-ob2-logs/independent-$mode-$order.stdout"
 done
done
python3 phase03-condensation-study/review/compare_condensation.py fresh-ob2-logs/independent-ea-forward.stdout fresh-ob2-logs
sha256sum fresh-ob2-logs/*.stdout
```
上述是包的独立复现方法。本轮实际复用了已固定的父与OB1 classes，重新核验全部604父项、OB1 8类、两源码/旧证据，再分别编译新增候选和运行作者/独立四模式。旧完整47/28属历史证据，未重新运行，不声称Minecraft/性能验收。

回滚仅需停止使用本隔离OB2，恢复原OB1包即可。源锁、地表、现有生成规则及存档不变。

四模式预期stdout：作者 `397053237e8143001e650585ee5a5f48599f0f52b20bf86ead7cba75fef0e1c1`，独立 `914185cd02cacac8597af0ce06430f323cba171a1a040c8cca649eb8c703b9e6`。源码/全部研究证据见包内逐成员SHA，现有地形评分与版本未改变。
