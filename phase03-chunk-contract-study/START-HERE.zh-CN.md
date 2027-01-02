# I2 / Q6 前置：真实 H0 到整区块坐标读取契约（研究 HOLD）

固定父：I1 0e7acbb530d4102c65185b630bf831b83cbb445f；原地理源码锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。唯一新增算法门为只读诊断 I2ChunkBoundaryActualGate（不新增生产地理算法）。独立审查 PASS_FINITE_JAVA_CHUNK_READ_CONTRACT，实际游戏接入 HOLD。

* 两种子 6542668978087074185、42；reference/B2b 各2×2相邻整区块，总16个区块身份、4096列，2048个唯一实际空间列（每种子1024）。四种运行模式，各41263检查/38拒绝，原始487个I1类逐字节不变，新增2 gate类。
* 独立绝对光栅、欧几里得坐标与精确BigDecimal CEILING oracle：126976字段全部精确相等；额外地址1164/66拒绝、候选724/71拒绝。独立旧门93597/75，10498先验；作者/独审/根目录从交付父包实际整脚本重播均一致。
* 两窗的1024/1024列真实规则高度及离散固体边界变化约−5格；负Y真实锚42(-9168,-6244)：firstFree−52、highestSolid−53，min0不兼容明确拒绝。不是全局效果或美观提升。
* 重要约束：firstAirAboveSolidY只是候选几何首个非solid边界，不是实际空气或Minecraft Heightmap。水及材料UNKNOWN，实际Minecraft block、heightmap、存档、线程生命周期、性能仍UNVERIFIED。不能让调用者伪造同revision WaterCandidate成为实际水权威。

## 接力入口
- design/DESIGN.zh-CN.md 与 ORACLE-SPEC.json：固定坐标、身份、输出语义。
- experiment/IMPLEMENTATION-EVIDENCE.zh-CN.md：代码/真实正反例、四模式、旧门。
- independent/REVIEW.zh-CN.md：独立审查与风险。
- experiment/final/ea-forward.tsv：完整真实诊断 oracle；四份等内容仅保存一份。GitHub归档使用确定性gzip形式（同路径加.gz；gzip -dk 还原）；独立oracle.tsv同理。原始SHA分别 a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208、ee61706281a38cc25ddea763748340cc5dc20fd2fd87b292819b87f2b656a692。
- Java21+Python3；从完整交付ZIP的根目录，或固定GitHub提交检出且解压上述两个TSV后，以 bash phase03-chunk-contract-study/experiment/REPLAY-I2.sh 重新构建487 I1类、2 I2类并逐位回放。原I1所需源码、fixtures及编译脚本已在父版。根目录的 package-replay.* 为实际从完整I1交付原件复制新入口重建证据，exit0；不将旧日志当新运行。

电脑Q5继续自己的既有固定父和实际FULL/保存/重启；I2只为后续Q6提供可复核计算期望，不能覆盖Q5结果、移交写权或直接写方块。待真实MC阶段测量map坐标、registry及BlockState、实际Heightmap等后再确定集成方案。回滚：不采用I2诊断，不涉及生产源码、main、原存档。停止写入。
