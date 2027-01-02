# S1-H3｜真实床面上有限假设体积基础汇流（MODEL_ASSUMED，HOLD）

固定原核心source-lock b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；设计 phase03-h3-study/design/DESIGN.zh-CN.md SHA a7e3581efc15cc77fb76237ef7b4f91a3974ddc5b2bca50c766289cc8842831e。H2有限skin-to-source托管只作前代独立研究，不作为H3供水；H3不依赖H1/H2/OB热力类，不启用B2b风格，不修改电脑Q5、生产、现有源、存档、远程。目标是为未来真实河网/沟谷适配建立一份可复验的**条件累积量**；不宣实降水、ET、流速、湖、水头、外部出流、真实海陆或者地形侵蚀已经落地。

## 最小设计与权威

新H3AssumedRunoff使用真实AirReferenceScope.sample持有的p1格网H0 BedCandidate对象及其完整CandidateRevision/绝对坐标。Scope.bind内部调用原SurfaceDrainage.analyze，所有实际外部cardinal face均OPEN_UNKNOWN（无假墙、无假出口）。不接受外部人工bed、预制D8、Boundary、地表水权威或H2人工tank结果。WaterState从真实H0全程UNKNOWN且无waterHeadY。

输入明确MODEL_ASSUMED，一份有限格网中每列恰好一条Supply，带原revision、绝对列、OptionalLong integrated suppliedQuanta/localLossQuanta。固定1 quantum=1/256 world-block³，是研究计量分辨率而非实物mm/day、气候时长或新的地理单位转换。Scenario显式id/revision/grid/抽象正步区间，不称真实时间。supplied与loss均非负，loss≤本地供给不借上游；所有列声明完整，重复/遗漏/多余、异owner/revision/grid/无效值拒绝。任意一个缺数整批UNKNOWN_INPUT无部分ledger；语法完整性先核，不让未知掩盖重复或错owner。输入只能为明确假设量，不凭ZonalForcing等未建立降水权威的输入伪造真实水源。

一次有界Kahn DAG累积，仅使用原真实DOWNHILL/PLATEAU_RANK的receiver。验证原边邻接、严格下降或等高且rank差为1；从不重选路径、平局裁决、洼地填充或平滑。每列本地净P−L与上游来量相加，一条原边最多一次；每个终端只留在真实终端列的条件未分配：
- OPEN_BOUNDARY/OPEN_NEIGHBOR：OPEN_PENDING_UNASSIGNED（并非域外流出）。
- LOCAL_NO_DESCENT：LOCAL_MINIMUM_PENDING_POTENTIAL（只是局部低点潜势，非闭盆/湖或实际储量）。
- AMBIGUOUS_DESCENT、UNKNOWN_BED、NO_SOLID_BED、UNRESOLVED_FLAT：UNRESOLVED_PENDING_UNASSIGNED（不强选路径或消失）。
- 已知路线内部throughput只是累计量观察，不是新增或可支用库存。精确总供给−显式本地损耗=sum所有终端hold；gross P/L、incoming及terminal全部Math.addExact/subtractExact，Long溢出整批UNKNOWN_MODEL_LIMIT无ledger。单Long.MAX可算只代表数值范围测试，不是实际可供如此体积。无浮点累计误差、无全局持久账户，重复同scenario是纯反事实重演，不新增/累加真实水。

Scope.observeCapacity只暴露原BasinStorage.observe独立几何诊断，不使用solveAssumed、假sill、假闭域、条件容量换头。坡面D8斜边不能宣为Minecraft方块水面真实连通。

## 实际固定双种子

固定Gold Grid(20860,−9604,9,9,1)共81列及42 Grid(−9308,−6128,25,25,1)625列，共706实际H0，不因候选结果挑选/扩大。Uniform显式条件输入每列P=4、L=1 quanta，净3，不称真实降雨损耗。

| 项目 | GOLD开放坡面 | seed42局部盆形 |
|---|---:|---:|
| 真实列 | 81 | 625 |
| 原DOWNHILL | 49（49斜边） | 528（275斜、253正交） |
| 原OPEN_BOUNDARY | 32 | 96 |
| 原LOCAL_NO_DESCENT | 0 | 1 |
| 条件总供/损 quanta | 324/81 | 2500/625 |
| 终端hold quanta | 243 | 1875 |
| 开放待分配 quanta | 243 | 1278 |
| 局部极小待分配 quanta | 0 | 597 |
| 最长已知D8路径节点数 | 8 | 14 |
| 最大累计quanta | 24 | 597 |
| 真实质量/水头 | UNKNOWN | UNKNOWN |

Gold终端条件量243/256=.94921875world³，**未实际流出**；42局部真实极小(-9297,-6114)条件hold597/256=2.33203125world³，另开放1278/256=4.9921875world³，终端总1875/256=7.32421875world³；仍不能称湖量。Seed42对另固定几何锚(-9296,-6116)独立observe(133.10839161263326)返回原已知条件容量20.433717076475431895232759416103363037109375000world³；observe(136.01862699915364)原嵌套几何拒绝SECOND_SINK_OR_NESTED、无容量，绝不由此补造蓄水头/流量。上述局地holding与观察容量不拼接为实际水槽、也不估外来水。

actual H0全部保留原unknown。实际706窗口仅出现DOWNHILL/OPEN_BOUNDARY/LOCAL_NO_DESCENT，H3的真实PLATEAU_RANK、AMBIGUOUS/UNKNOWN/OPEN_NEIGHBOR/NO_SOLID/UNRESOLVED分支正量触发未在此窗观察，标UNVERIFIED自然分支覆盖；不扩大样点或造实际床以满足绿色统计。原S2a controlled拓扑回归实际覆盖那些已有地形边界；代码对那些原terminal明确保持未分配，不能从中宣称实际湖河。

## 作者实际验收

Temurin21.0.13.1+2。H3只新两个源，javac --release21 against pilot-root/clean/classes。最终clean14新增class逐位同初编最终类；单唯一路径runtime470class等于456原完整class+14新类，无覆盖、无OB/H1/H2类。唯一源函数调用旧SurfaceDrainage、BasinStorage、AirReferenceScope，无第二套D8算法。

4模式 -ea/-da × forward/reverse 均实际exit0，stdout与706行actual.tsv逐位一致。每模式10场景（两真实格网各uniform/zero/single point/nonuniform/Long.MAX单源），38,150检查、40非法拒绝、6UNKNOWN、4overflow，另2场真实scope两线程并发纯重演与反序精确相同。独立数学对照在作者门针对每个真实净源逐路径累加，严格以旧真实receiver为权威，和候选Kahn每列P/L/incoming/throughput/terminal及全分类总量对照。两个正gross Long.MAX且每列net=0也整批overflow；单Long.MAX有限且可表达通过；未知供给、未知损耗、零及同一source loss超额分别验证。任何不成功后原scope合法重演不污染。

首作者门曾因endsWith("uniform")同时匹配"nonuniform"而误套主例总量预期导致exit1；原源码及真实失败日志在failed-fixture-initial保留，修正为精确"/uniform"后原主例预期和全部独立路径断言不降门槛，核心源始终不改。最终冻结源码与输出SHA明确。

原依赖定向真实回归：SurfaceDrainageGate 18,690列/700,439检查/21拒绝、BasinStorageGate 625列/1,202检查/22拒绝均实际exit0、stdout与冻结原件逐位同；原7个地理输出文件实际SHA全部相同（legacy/exact-outputs.tsv）。原core 105源43fixture456class/OB1–4锁实际核对exit0，H2两源码、528运行类锁检查exit0，无任何前代文件写入。本次因核心原样不重复全47+28大门；实际MC/FULL/NBT/GameTest、存档、性能、实降水与侵蚀、方块尺度面连接、真实水头仍UNVERIFIED。

## 可复现输出与后续游戏用途

ea-forward.tsv 每真实列含bedY、原route/receiver、显式供损和沿边throughput/终端holding、来源状态。conditional-route-map.png（208KB，实际生成并目视校验）左两格网真实H0，右同一条件输入的累计量，不是水；箭头仅对累计≥12的route作显示（不影响算法）。42真实低点处出现明显集中，Gold真实斜坡导向open边界；这份条件空间结构可作为将来真实供水校准与玩家可见沟谷/河道候选的可审查输入，而非当前已完成河流画面。实际河网需真正降水/ET/入渗权威、真实边界接续、可控侵蚀和方块通道/游戏测试。不能以此图打美观或真实世界得分。

REPLAY-H3.sh 从归档根验证原源、独立编译原456类与新14类、唯一runtime、实际4模式重放、原H0 source回放及旧drainage/basin 7源证据精确验证。脚本bash语法检查通过，实际子命令已执行（作者旧门调用已锁定原H0 TSV；此wrapper用真实原H0 gate再生成该输入，不需归档重复大型TSV，未另行整个wrapper重跑）。回滚只需不用H3新增研究类，无世界数据/生产文件写入。

最终SHA256：
- H3AssumedRunoff.java a77630c297220e7c49263b5af60abac51b9bfac8a6b50a90c131ada825f22338
- H3RunoffActualGate.java c586e48e2865a689fe1b91781695e184250cddc9e17ced9c71b17cc8f61cfa90
- 14新增类清单 401c5afcce24f774a68fedda7ae2e95bd7f14925c19cc8fe5371d2435e5928a4
- 470唯一runtime清单 77349667c20a4040cbe25b998b366fdb95565229f2ad30fa3349b142bcd0247f
- 706列TSV f6d3eca6705ccad69ca936abe2fc1d505d3523c897f2182ced206bc7e0050392
- 4模式stdout 2f0b830020e57c4254b85b7ced9b439b10bbe4e49179dc31aee36062498f0946
- 旧7输出锁 97b07a1d86daa571a10e14d389be665c514f34d3444d710e077cd69580d4af9a
- 诊断图 8d66938476de9c90989c51c3d14c3977ffa444d9edc31ff60963922aa181c10c
- REPLAY-H3.sh b996320ccf3325e79cf3e2a09da7c092ded88f880148a1c6639ed7480dd27f08

作者门PASS，正式项目HOLD；已冻结源码并停写，等待独立终审及负责人决定后续，不自动进入正式发布或世界写入。
