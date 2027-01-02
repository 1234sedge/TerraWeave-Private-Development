# H3 独立验收
**PASS_MODEL_ASSUMED_FINITE_D8_HOLD**：明确外部假设供给的有限静态汇流分账正确。实际自然水源、真实降雨/河流/湖泊/水头、生产适配仍HOLD，不说已经有自然雨水系统。

## 真实输入边界
原ZonalForcing.latitudePrecipAt外部契约是[0,1]无量纲背景指数（内部临时pMm已转换为pMm/(pMm+900)，不能冒充当地实际年/月/日降雨），TOA W/m²也不是地表雨量或蒸散；SeasonalWind仅上下风方向，RossbyBackground/ClimateTerrainSupport也没有水汽阶段收支或可用实际地表库存。本轮正确不使用这些代理产生供给，也不调用H2人工槽派生credit。唯一新输入是显式MODEL_ASSUMED供给P与本地处方损失L的整数1/256 world-block³量子、非负L≤P、完整实际grid、抽象step；不引入kg/m³物理尺度、日降雨/年雨量或真实流速。

使用真实AirReferenceScope及已有SurfaceDrainage原D8/plateau receiver，不接任意caller bed/route/outlet；所有外边界OPEN_UNKNOWN，终点holding/unassigned，不是对外排放，local最低点为潜在holding不是已蓄水闭盆。所有格的H0原水UNKNOWN/head empty。原BasinStorage.observe独立提供条件几何容量，不用于假设水量变真水头。Scenario与输入是纯重放反事实，既不是库存或耐久事务也不可跨场景/世界累加。本次不增加气候高精模拟。

## 固定与构建
H3AssumedRunoff.java a77630c297220e7c49263b5af60abac51b9bfac8a6b50a90c131ada825f22338；H3RunoffActualGate.java c586e48e2865a689fe1b91781695e184250cddc9e17ced9c71b17cc8f61cfa90。独立javac --release21最终两源fresh编译，14作者新增class逐字节同，初冻结14（含独审）与最终同。唯一独审runtime475 class（作者470+5独审类），全部major65；固定源锁b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3 105源/43fixture/456旧class逐SHA无变化。早期作者gate错误将nonuniform尾缀也匹配uniform，原exit1保留；实际diff仅endsWith("uniform")改精确标签endsWith("/uniform")，不放宽数值检查/不改核心。独审异质oracle从初版通过，最终作者gate706点/10场景/38150检查/40非法/6UNKNOWN/4overflow独立实跑stdout及TSV与作者实际归档完全同。

## 实际独立复测
独立原固定源码实际生成876个真实双seed格网列（Gold9、42盆25，以及独加Gold7/42盆11裁窗），全部旧H0水UNKNOWN。先独立通过真实床面坡差/实际距离求原唯一D8接收对照，检查严格下降、rank递减、边界、无循环；再对每个源沿实际path逐个累加，不复用作者Kahn算法。固定4场景×876=3504格的独立integer oracle：均匀P4/L1；异质按固定绝对格序i的P/L；单格256供给；全零。真实不同裁窗验证有限范围不是天然流域，不合并其量。
- Gold9：81格，49降/32OPEN、49对角、最长8步，净243全部OPEN_PENDING。Gold7：49格、25降/24OPEN、0对角，净147全部OPEN_PENDING。
- Seed42盆25：625格，528降/96OPEN/1局部最低；275对角、55合流节点、最大入度4、最长14步。均匀净1875=1278开放holding+597局地最低holding，真实最低(-9297,-6114)。裁窗盆11：121格，80降/40OPEN/1最低，21合流、净363=120开放holding+243局地最低holding。两种裁窗同最低，但不同给定水量持有结果，不能声称全真实流域或实际湖容。
- 原seed42独立观察anchor(-9296,-6116) ceiling133.10839161263326仍精确条件容量20.433717076475431895232759416103363037109375；更高136.01862699915364为SECOND_SINK_OR_NESTED，无容量；两者均不是实际水头或库存。

EA/DA×forward/reverse 四次真实exit0，每模式38,858检查、116非法拒绝、16成功场景（全部3504格逐字段/route/receiver/incoming/throughput/terminal/totals exact），8缺失无ledger、8溢出无ledger，16并发纯重放一致。全部stdout逐字节SHA e4c86566cf921ca40a780e6d470769b3486365a0e4147dd4b86f74963afaa344；最终fresh正向再次完全同。对同一不可变Scope反复调用不累计，不以throughput内部和重复计入终端closing。Long.MAX_VALUE单源全部到唯一终端的持量精确Long.MAX；同一量全作为处方本地损失则净0；多格gross供给/损失溢出即便每格净0仍整批UNKNOWN_MODEL_LIMIT、无ledger。零与缺项分开；未知行不能掩盖其他重复/错owner/错格/未注册，invalid顺序对照通过。异WorldKey/seed/dim/revision/epoch/grid/pitch、负/超本地loss、无登记、缺列/重复/空/null、错误抽象interval均拒绝。输入OptionalLong没有NaN或任意物理浮点单位入口；不要把类型隔离夸作浮点实际负例。

证据：真实图 actual-graph.tsv SHA659da022ae821093298a57250f0f552f9503cb98be52a7e5d547c68df86750e6；独立逐格oracle-rows.tsv SHA59b015d2abe8fe9b7affde490b1915aaff90f132a2982d8ffe566a550553e8be；概要55e614bbd44c9854c65b4dc07fc94d92041965c629b292e3eed510c719bb9345。真实样区未观测PLATEAU_RANK/OPEN_NEIGHBOR/AMBIGUOUS/UNKNOWN_BED等特殊节点，代码明确保留原rank逻辑并UNRESOLVED/OPEN holding；其新H3实际自然出现证据UNVERIFIED，不能凭受控旧地形反例冒充。原地形门实际回归了这些受控拓扑检查。

## 旧回归与结论
独立2直接相关旧门SurfaceDrainageGate700439、BasinStorageGate1202（合计701641）真实exit0，stdout冻结逐字节同，7份旧几何/容量/受控TSV实际SHA全同（evidence/old-output-hashes.json，资源用时观测明确未当确定性oracle）。原H0真实床面直接再取、冻结旧H0 TSV作为旧门输入。无重复全47+28、OB1–4、H1/H2或game/性能测试；禁止推断新版实际MC通过。
当前实现可作为后续**明确有物料授权时**的精确有限汇流参考；不是自然供给机制，也不给项目或真实地貌加分。下一步优先实际MC和明确实际水源/外部水权威，避免在没有可信气候/含水量的前提下不断叠加抽象模型。独审停止写入；不改生产、协议、远程，无JAR发布。
