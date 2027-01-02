# H6 | 真实跨 tile 有限几何拼域门

状态：隔离研究预登记；不修改历史地理核心、不调用实际MC、不写世界/远端。固定原核心 6618dd4fe242617b7a76853925d4ec779fb42d2c；H3、H5、I2 是现有实际有限几何与坐标证据；H4a 外部自然供水仍 DATA_HOLD。PC Q7c3 单独实际集成，无本项目写权。电脑派单 H6 8303093113 已由负责人确认同项范围。目标是以后地理分块读取不把自己的裁切边界误当河流终点；不求新填洼算法、全球流域、实际水位、真实供给或物料结算。

## 1 已有模块与真实缺口

|源码|证据与权威|不直接复用为|
|---|---|---|
|pilot-root/payload/src/research/tw/geo/AirReferenceScope.java 的 sample、sampleAt|一次指定列列表调用真实 prior 和 H0；私有构造、Map.copyOf、重复/预算检查，每列完整 CandidateRevision、WorldKey、profile、实际水 UNKNOWN、head 空；已有16384列预算|可凭相同数值伪造或从别的 owner 转赠的现成 Sample；没有拼接独立 scope 的公共入口|
|src/core/tw/hydro/SurfaceDrainage.java 的 Grid、Work、routes、edge、escape|完整绝对规则栅格，每列唯一，外部四向面唯一，网格内部 face 被拒；OPEN_UNKNOWN 节点提前终止本地有向路由；D8要两个正交中介床已知，不要求其高程低于端点；条件 minimax 只描述至裁切未知边的几何可能性|对角块面实体通行、物理出口、实际降水或水头；不把各小 tile 的 Result 当可直接合并的真流域|
|H3AssumedRunoff.bind 真实源码|从一个真实 AirReferenceScope 取完整格 bed，建立总外圈 OPEN_UNKNOWN，再调用原 SurfaceDrainage；H3 route 仅另有外部显式假定预算的实验账|自然供水；外部独立 tile 没有合并入口；不得通过 H3 量账建立新水权威|
|H1DepositView/H2|既有 OB3 人工槽沉积的只读投影与单次假设存量借记；不能替代真实接收库存|跨区域自然水权威或本项几何拼接；不可重复累计|
|H5 Frozen nodes.tsv|嵌套实际 H0 裁窗，证明未知外缘 minimax 随窗变，D4 与 D8 可不同，局部容量可稳定也可明确失败|各局部 cut 之间的真实自然排水终点|
|I2|同规则、同双seed的真实16×16 chunk坐标负值与正值、直接与分区/逆序等真实性；H0->首空固体边界|真实MC方块、实际水、运行时高度图；I2未验证跨tile水文拼接|
|src/core/tw/land/FaceTopology.java / EpochSettlement.java|包私有材料矩形半开几何，实际正长度共享面，检查重复/空档/重合；LandResidual.Face 额外 mobility、材料 owner/epoch 结算前提，EpochSettlement只接受VALIDATED_CLOSED|把材料账或假定材料对象当D8连通、用二维对角角点当有长度共享面、无库存时制造跨区水量结算|

原核心关键源码实际 SHA256：
- AirReferenceScope 0dd6ada8cd1bb1fd0f4a772ffff9e74c719f026c34445cabcb37e760b84f7b51
- SurfaceDrainage 4ba995513bce5046e561476dc4092f09e76cdc0edc50f3b282820dfd75a322b4
- FaceTopology 68f7aeb61835008a1963e4087f2193203b176430d63d47e607d3eacb21de2935

既有 SurfaceDrainage 已能一次完整矩形求解，不复制 D8/plateau/minimax 或添加第二套 basin solver。缺口恰在独立绝对 tile 的真实性、完整性和 owner 边界，而非物理模型。

## 2 最小方案与对照

A（采用）：在独立研究 scope 锁定 Mapping/revision 和矩形/分区布局。由同一 scope 私有发行各 tile，每 tile 独立真实调用 AirReferenceScope.sample(mapping, columns)，不先全域采样而后伪称独立采样。tile handle 封装私有 child scope，保留真实 bed 对象，拒绝拿 caller-supplied BedCandidate、Result、boundary 或其他 source owner 替代。对输入 tile 集合逐格验证后建立总域，唯一一次原 SurfaceDrainage.analyze。不调用 H3 route、不调用 H1/H2 水量账、不重写原核；独立完整直接采样只用于测试oracle。可纯重演，不持久、无真实时间、不自动写任何水量；相同 owner 同坐标重新发行可看作同一格的独立不可变证明，合并重复格仍拒。

B（拒绝）：直接拼接4个局部 Result，或各自条件最小逃逸直接向邻 tile 声称出口，或将 FaceTopology 泛化成跨包新接口。局部 OPEN_BOUNDARY 已遮蔽其真实下坡/同高邻接；拼接这些路由无法恢复真实局部 D8，局部 minimax 的未知域 cut 更不能被当已认证出口。若以后必要，可研究用完整 WorldKey/revision/pitch、有限内部面和同源信息定义区域连接，仅在实际全球处理成本/需求获证后另立 task；本轮利用一个有界原求解器即可，不造分布式/多层架构，不迁移 FaceTopology，不新增库存字段。

## 3 固定样点和精确形状

两个真实有限域，均 p=1、32×32，外圈为未知，四边32个面，总128个 exterior cardinal face。每seed使用冻结 reference WorldKey('09-public-macro-map',seed,'overworld','reference')、VerticalProfile('S1a-test-overworld-v1',-64,320,63)、H0 Mapping(epoch0,160,64,304)。不启用未知产品style。

|seed|总域 x0,z0|H5已有真实锚|
|---|---|---|
|6542668978087074185|20848,-9616|20864,-9600|
|42|-9312,-6128|-9297,-6114|

两个预定布局（以总域最小坐标为原点）：
- 四块16×16：偏移(0,0),(16,0),(0,16),(16,16)。绝对半开坐标覆盖不重叠、无gap。每块64本地周边面，4×64=256；内缝实际唯一cardinal 64个（两条32缝），每面两次局部周边 incidence，故256−2×64=128真总域外部面。排除真正外圈后，116真实列在任一内部缝旁（60+60−4）；同一完整矩形共有1984内部 cardinal pair（32×31×2）。
- 两块16×32左右条带：偏移(0,0),(16,0)。每块96周边面，192−2×32=128，唯一内共享面32，60不在真外圈的缝旁列。全域1984内部 cardinal pair 不变。
- D8跨缝实际 diagonal 可以同时跨两条缝，仅表示原图八邻 geometry；四块共同角无正长共享cardinal面，不增加虚构face。完整真实已知两正交中介方能有原D8对角路径；本轮不验证实际Minecraft水面/方块通道。

## 4 接受合同（G1–G4）

输入：scope下真实Mapping/expected revision 和固定总域/layout；验证正维度p1、绝对网格边界、固定分区和预算。由 scope 对精确 tile Grid 内部真实采样，tile.column集合必须与网格完全一致，拒绝未登记或错位形状。scope 与各 tile owner是不可伪造的私有对象，不能仅靠相同 seed、revision 或 SHA 判同一 scope；实际 bed对象引用在拼接后仍是原 child scope 里的对象。所有样本必须核完整 world/dimension/rules/profile/datum/producerVersion/epoch、source 与 bed/water/coord 相符；actual water UNKNOWN 和 head 空。空/缺床按原核 UNKNOWN，不填高程，研究有效结果不强行宣称全部实地已知。选定数据本次预期完整，由实测判断。

Join：
- zero/null、缺 tile、重复、部分错位、明示重叠/非约定形状、错 pitch、超预算、其他 owner（即使同配置的独立 scope）、异 seed/rules/profile/revision/layout 皆拒绝；不静默填补或覆盖。
- 先完整校验无 overlap/gap，再在总域 canonical absolute z-major 顺序取真实 BedCandidate；边界条件只从总域 Grid 推导，每个外部 cardinal face 恰一次，全部 OPEN_UNKNOWN，outsideBarrierY empty。内部 face 不提交任何外部类型，由原 grid adjacency 得出。原核一次求解，未输入小tile局部 Result。没有隐式缓存全局或 owner 状态写入。
- 输出原 SurfaceDrainage.Result，node.bed 引用同 child 原件；可另输出 scope/布局/采样列核对和几何证据，不提供实际 water、库存、自然出口、真实容量或自动流量接口。

## 5 真实门（作者与独审分开）

(a) 在相同 Mapping/seed，另从真实完整32×32独立 scope 直接按原 bind/analyze 做对照；每seed1024真实唯一绝对列。四tile与条带组装结果逐行对独立完整对照：
- 完整 exact grid/revision、source version、bed raw bits/缺失状态、实际 source object identity 在各自 scope 内（独立完整对照只比较数值+身份字段，不要求跨 scope 同引用）、所有 ordered boundaries。
- 每格原 Route、receiver绝对列、plateauRank、hypotheticalEscapeY raw bits及空状态、declaredEscapeY空完全相等。实际水保持 UNKNOWN/empty，未将 finite escape 写水头。
- 同一组 tile list 逆序、另一布局及不同采样顺序独立构建结果相同；不再增加性能/JVM/全旧Suite轮。固定只能使用两seed两个域，不为追求正例再挑坐标。
- 双布局共享cardinal唯一计数，内间接触无外部face；比对各自单tile原核只作旧输入负对照：内缝独立裁窗被OPEN提前终止，但完整拼接后真实路由可恢复，报告变化数及跨缝实际receiver，不能称自然河流。对角路由只在原图规则成立时保留。
(b) 负例按上述具体拒绝原因，特别 equal revision foreign owner、重新发行同tile重复、错位边界、形状缺失、pitch、跨seed及layout。私有API不允许直接传入伪造bed/face，能确定的 compile/access 屏障注明；实际执行异常与静态推断分开。未实测负例标 UNVERIFIED，不能用于PASS。
(c) 本轮无水量输入，无转移账，不能称材料/水量守恒；无自然水供给、外部路径证据、全球流域和实机方块接入，保持总体HOLD。结果若同原核不能逐位相等或实际跨缝缺有效证据，暂停查 owner/形状根因；不新增第二套路由或遍历全世界。相同有限域完整重建通过即可冻结，下一项优先实际游戏权威缺口。

## 6 已有实际旧证据（非本轮实现结果）

我只读取冻结 H5 25×25 nodes.tsv 并按本轮固定16×16布置重新计算已有 receiver 是否跨缝；不重跑 H5 或伪造32×32结果。GOLD旧实证45条有向边跨四tile（其中23跨左右缝、45 diagonal），坐标(20863,-9600)→(20864,-9601)实际跨两轴四角。Seed42旧实证24条（9跨左右缝、19 diagonal），(−9297,−6118)→(−9296,−6118)是正长度cardinal跨缝。上述样点在新域严格内部，若床完全一致，唯一严格本地下坡选择应保留；实际新域总receiver数量由作者和独审真实运行报告，不预写为45/24。旧 H5 的裁窗 minimax 变化证据已足以表明不能把局部 cut 当自然流域终点。
