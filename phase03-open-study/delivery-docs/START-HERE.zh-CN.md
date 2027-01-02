# TerraWeave A′ S2b3d.2a-OB1 开放边界独立研究包（HOLD，不可安装）

本包包含完整冻结父研究源码与可独立编译的新增隔离实验、作者测试、独立复测、原始日志和接力记录。**不是 Minecraft 模组 JAR、没有新生产版本或真实天气发布。** 原父源码锁不变。

## 阅读顺序
1. 本文、`NEXT_AGENT_PROMPT.zh-CN.md`、`SCORECARD.json`、`LESSONS-AND-CAUTIONS.md`。
2. `phase03-open-study/root/TASK.zh-CN.md`（冻结范围），`phase03-open-study/design.md`（实际调用链、科学依据、方案/验收），`phase03-open-study/experiment/src/...`（新增隔离研究代码）。
3. 作者真实结果与 `phase03-open-study/review/REVIEW.zh-CN.md`；独立150案例、293检查、1496高精度字段及四模式原始日志。
4. `parent/S2b3d2a-complete-source-payload.zip` 是完整冻结父研究源码、43 fixture及旧构建工具；先校验附带SHA256SUMS。原父正式核心、旧回归、数据权威不改。

## 独立复现（Linux，已验证JDK21.0.13.1；此处为便携复现命令，非新的FULL服务端测试）
解压整个本包后在包根目录执行；选择全新目录，避免覆盖已有结果。固定 JDK21.0.13.1，`JAVA_HOME` 指向其安装路径，Python3.11+。如使用其他JDK21版本，class字节锁可能明确拒绝；不用放宽旧锁。

```bash
set -euo pipefail
export PATH="$JAVA_HOME/bin:$PATH"
sha256sum -c SHA256SUMS.txt
unzip -q parent/S2b3d2a-complete-source-payload.zip -d restored-parent
python3 restored-parent/payload/research_entry.py verify --payload restored-parent/payload
python3 restored-parent/payload/research_entry.py build --payload restored-parent/payload --out fresh-parent-build
mkdir fresh-ob1-build fresh-ob1-review fresh-ob1-logs
# 同一候选只编译一次，独立审查如需独立编译另行执行。
javac --release 21 -cp fresh-parent-build/classes -d fresh-ob1-build phase03-open-study/experiment/src/tw/experiment/OpenBoundaryExperiment.java phase03-open-study/experiment/src/tw/experiment/OpenBoundaryActualGate.java
javac --release 21 -cp fresh-ob1-build:fresh-parent-build/classes -d fresh-ob1-review phase03-open-study/review/src/OpenIndependentProbe.java
for flag in ea da; do
  for order in forward reverse; do
    java -"$flag" -cp fresh-ob1-build:fresh-parent-build/classes tw.experiment.OpenBoundaryActualGate "$order" > "fresh-ob1-logs/author-$flag-$order.stdout"
    java -"$flag" -cp fresh-ob1-review:fresh-ob1-build:fresh-parent-build/classes OpenIndependentProbe "$order" > "fresh-ob1-logs/independent-$flag-$order.stdout"
  done
done
python3 phase03-open-study/review/compare_probe.py fresh-ob1-logs/independent-ea-forward.stdout fresh-ob1-logs
sha256sum fresh-ob1-logs/*.stdout
```
预期作者四模式 `16647245cc118de5faa787ee83c27b4264b6771fd081bdc30645639ea6a0a0c4`，独立四模式 `b01f35562ede89c46a9916a8f56d4c810afa97ff53245ea065d2c38237b49195`。本轮确实执行了这些隔离检查与父`LocalThermalPilotActualGate forward`，作者与独立审查分别编译候选并比对8个研究class；冻结父源码及其原class逐字节重核604项。上述便携命令的父干净编译路径不是本轮重新执行的全旧构建；若需全旧47门可按父README加`--gates`，不可将历史结果冒充重新执行。

回滚：原父研究源码锁及全部现有文件未改变，隔离OB1无生产调用者；停止使用隔离实验、保留父包即可，不动任何存档。后续若要接入真正日步气候，在批准后使用唯一热力权威、明确共享边界/尺度和相变账，不能把当前条件冲量当正式天气结果。
