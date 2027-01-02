# TW-H1-PC-001 — H1 局地机械沉积研究视图（HOLD）

本交付只含独立研究 overlay 和测试，**不是完整 TerraWeave、不是可安装 JAR、不是实际降雨/河湖/水头/水文库存的新增实现**。冻结父 commit 6618dd4fe242617b7a76853925d4ec779fb42d2c；父 source-lock SHA256 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。原源码/测试/世界/协议均不改。若停止试验，直接丢弃 overlay 即可回滚，无持久状态。

## 根因与决策

- 冻结真实 H0 样本由同一 AirReferenceScope.sample(mapping, columns) 提供，保持原绝对坐标/WorldKey/epoch/映射，原 WaterState UNKNOWN（未知≠干地/湿地）。
- 原 SurfaceDrainage 是连续床面 D8 几何，OPEN/未知/模糊不能作为真实水路。BasinStorage.observe 仅有限几何条件容量，solveAssumed 则要求人为闭域与积分水量。EpochSettlement 是固态活动层与共享面闭域账，不是水量结算入口。
- OB3 有限试点已向人工 skin tank 记入机械移液，OB4 只做空气再平衡，skin 库存冻结。将整个 receivingLiquid 当水文增量或把名义增量再作为新水库入账都会重复记账。
- 比较 A：直接把 OB3 水量接入 BasinStorage.solveAssumed，或接入固态 EpochSettlement；虽然看似得到水头/出流，却会用人为边界、混淆质量/几何体积、重复原 skin tank 的入账，不具物理授权，拒绝。
- 比较 B：读取被原 OB4 接受的同一真实 OB3 receipt 中的机械增量及参考焓，做等价单位转换并附真实 H0 几何路径，不实际改库存、也不执行水路搬运。该纯派生视图是本次最小方案；开放/歧义/局部洼地均只诊断，不新增水。
- 若未来确需把 skin tank 内增量移入实际地表水权威，先建立统一原子事务，明确原库存借记、地表接收及热/相/质量账、真实外部边界。H1 禁止先实现该事务。

## 接口与数值

- H1DepositView.bind 已登记 AirReferenceScope、完整 CandidateRevision、单位格网；所有边界保持 OPEN_UNKNOWN，仅使用 source.bed()，不接受任意外部床/外部路由。
- describePath 复用原 D8 的 node/receiver，停止于 OPEN_GEOMETRY、AMBIGUOUS_GEOMETRY、UNRESOLVED_GEOMETRY 或 LOCAL_MINIMUM_ONLY。路径本身无水量输移含义。
- observeCapacity 只是单独暴露原有 BasinStorage.observe 条件容量，以调用者显式选择的试验 ceiling 为输入；不计算或宣称实际水头。
- evaluate 接收一种显式反事实 Scenario 与有限候选列。唯一列，批内重复先拒绝，方法内部产生 OB4/OB3，因此不接收可伪造数字、同一 OB3 再作为另一输入或 H1 结果回送。跨调用同一场景纯复现，不累计、不持久化。禁止声称跨批次跨进程交易防重。未知场景缺项/拒绝时返回空数量，不把未知转为 0；任一未知则无合计。
- canonical PilotProfile-v1 唯一绑定，原 profile 提供 scale=1m/block、area=1m²、rho=1000kg/m³。量 M = ledger.transferredLiquidKgM2 × area；Vsi=M/rho；Vworld³=Vsi/(m/block)^3。参考焓 E=ledger.transferredEnthalpyJm2 × area。精确 BigDecimal(double) 表示源浮点（正是二进制值），精确除法，超出已支持尺度不回填近似值。
- 原机械 ledger 完整保留（包括 donor/receiver 水量、焓、压力残差）；名义交易量不冒充原两个端点数值差逐位一致。OB4 receivingLiquid/skinT/enthalpy 位相同核验，且只按原 T_ref=273.15K 参考液体 sensible heat 证明机械焓权威，不产生潜热或重新凝结。
- 原 LocalThermalPilot 只认可 GOLD seed、固定 WorldKey/Mapping/Revision 与 2 个绝对锚。第二 seed42 正向只验证真实 H0 几何/条件盆容量，热力严格拒绝；未产生第二 seed 的真实或模型水热收据。实际试点两个位置仍是空气+人工皮肤水模型。

## 真实验收与复现

固定父源码由原 research_entry.py verify/build 独立编译，105 Java、43 fixtures、456 class 全部与原锁一致；只使用 Java21 jdk.compiler 模块以 -source 21 -target 21 运行（本执行环境无独立 javac/ct.sym，未宣称 --release 21）。OB1/OB4 同源候选重新编译，OB4 唯一 overlay（无旧OB2同名类混入）；按原 class SHA256 清单精确验证且额外拒绝多余类。完整复现：在一个精确只读 Git checkout 和新的隔离输出路径下执行 `bash run.sh /path/to/checkout /path/to/fresh-output`。既有冻结 root 中禁止生成产物。若原 class oracle 与本地 JVM 工具链不匹配，停止而不是改锁。

实际 H1 证据见 evidence/；原 Java 源锁列于 JAVA-SHA256SUMS。GOLD 两锚各有 5×5真实格网与1×1边界对照，第二 seed42另有3×3及既有25×25条件盆观测。实际两个 GOLD 锚最终几何路径皆到开放边界（3步），不能把0.25kg条件视图当实物流出。seed42 同原固定位点条件盆容约20.433717世界³、嵌套情况无简单容量；与机械转移不混算。旧地理/水文/固态/OB3/OB4门由独立复核端重跑，作者不重复昂贵全量；作者实际编译原锁和执行 H1。未运行Minecraft、FULL/NBT/存档/视觉、真实降雨、水路输运、跨JDK或端到端性能。单 GOLD CPU流程耗时只作局部试验参考。

后续：先验证实际地表水库存和边界权威及 skin-to-land 唯一借贷，确定相变/能量延续与局地流域；才能讨论实际雨水、河湖、沉积和终局 Hn。避免先扩展生态或修饰地形掩盖水量错误。
