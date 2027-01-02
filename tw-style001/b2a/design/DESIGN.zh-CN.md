# STYLE-001 B2a｜单项上游丘陵机制灵敏度（预登记；隔离 HOLD）

授权边界：B1已归档3e3a3334a8787d96d66f83b152ed526c5adbe6b1，当前用户要求尽早可玩、减少不必要模拟，电脑侧独立 H1/MC 接入准备并行。手机只做一项可独立验收、可回滚的上游地貌响应研究，不更改生产源码、旧存档、源锁、版本权限或远端；不延误主线。本轮不做全球物理或完整西欧视觉验收、不以H0压缩冒充真实世界地貌分布。父研究源码固定6618dd4fe242617b7a76853925d4ec779fb42d2c（Stage A/B1 已核实），核心锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。

## 1. 实际根因与可选路线

阅读实际 core/tw/geo/NonVolcanicMacro.java L63–127：hillProvince不是地貌标签或无条件噪声，而是已有地质条件权重，受陆性代理land、sutHills（缝合带门控与埋藏衰减）、uplHills（隆起/克拉通伸展/沉积）、高山mtn抑制、岩壳代理及克拉通共同控制。原实现 L77–82：

    burial = 1-.50*max(forelandB,coastal)
    sutHills = smoothstep(.25,.75,sut.wide())*burial
    uplHills = .6*upl*(1-cratExt)*(1-sed)
    pv = max(sutHills,uplHills)
    hillProvince = pv*land*smoothstep(.62,.90,c)*(1-.5*crat)*(1-smoothstep(40,140,mtn))
    hillRelief = hillProvince*100*.20             （当hillProvince>0）

原 Geometry record L16–21 暴露该合法成分，原 compose L132–139 将 hillRelief 与山、褶皱、盆山结构、海沟、前弧、变换带等共同构造 tectRel，再计算海岸门控及 detail。它不是局部地形随机标签；也不能由此推断世界平原/山地比例已可精准控制。此前B1仅为高位H0压缩敏感度，与本上游成分不同。

方案 A（本轮选择）：只对已有 hillRelief 成分 **乘0.75（原1.0）**，不改变 hillProvince、地质门控、现有高山成分、海岸算法、纬度、噪声、坐标尺度或其他常量。使用真实 NonVolcanicMacro.Sample.centerBase（无可见火山的同源守卫中心），候选通过相同 compose 内核求出条件结果。这个25%幅度衰减是试验信号，不是产品参数推荐。正向丘陵项预计已知上限约20（冻结样本确有20；不新增 clamp 假装全局证明），最大对应输入项减少5；在饱和hillProvince=1的区块可能仅产生恒定高程偏移，不改善坡度/起伏，必须诚实量化。没有证据说明提高“平原占比”或改造大山，也不能把纯减高直接等同美观。

方案 B（暂不采用）：调 regionalDetail 的26*reg 低频幅度（L119–126），并非丘陵专属，含负/正向地貌、地质沉积门控、coast detail；还可能抬高低谷、改变下游海陆、真实路由/火山中心，不适合当前单项按期交付。其他路线如isoFull或密度/构造/火山强度全局压缩更广泛，不能作为未经批准的“西欧偏好”旋钮；已拒绝H0 cap、第二套全局地貌模型和噪声标签拼图。若A的实际样本坡度变化不足以支撑产品，不加参数补丁，直接标HOLD并进入下游更有价值任务/后续根因研究。

## 2. 最小独立实验接口，不冒充真实上游作用已上线

真实链：TectonicContext.Session.rawMacro(absolutePoint) → MacroHeight.Sample → NonVolcanicMacro.Sample（真实owner、position、sourceVersion）→ Geometry/centerBase；MacroHeight.complete（L25–50）另叠加活火山、VolcanicCore correction、最终native cap。NonVolcanicMacro.climateNodeGeometry与guardedCenterModel（L45–61）也共享 calculate/compose。如果未来改生产 calculate/compose，地形、原火山守卫及气候支撑必须同时有相同有效规则/版本/owner，完整成分重算，cache按完整WorldKey/config隔离。仅重用旧可见火山或旧海岸纠正将产生不一致；本轮不做这一高风险整合。

实现可在授权隔离目录增加最小同名 NonVolcanicMacro overlay，保留原源码；原 compose 签名继续走共享原算法，新增**包级**显式 hillReliefScale 参数的相同 kernel。不公开可随意外部构造Geometry的生产入口，不使用全局可变配置。旧 scale=1.0在算术原顺序中使用原 g.hillRelief，最好原助函数直接走原分支，确保位级；新scale=0.75只替换此一项，然后由**原海岸门控**和原detail公式共同重新计算，非直接 oldY−.25*hill。不得新写一个地貌 compose、复制多套生成模型或将旧点的候选值伪装成新的完整 MacroHeight.Sample。只输出 research receipt，例如 CONDITIONAL_HILL_COMPONENT_SENSITIVITY，绑定明确研究参数版本/摘要、完整WorldKey和绝对坐标及真实source。候选Scope获取自己的真实 rawMacro受控来源，不能接受任意构造 Geometry 或错误 owner。结果不可作为新的H0/MacroPrior/WaterCandidate或真实MC世界输入。

所有真实点首先验证 scale1.0 replay 的 Components 全字段 rawbits 等于真正旧 centerBase（visible inputs零）；同时作者旧默认全原始输出回归且独立复测（精确原目录源/旧类不改）。Scale0.75时，原地质Geometry和hillProvince不变，输出对付原formula的差。两个结果皆保留条件非火山中心语义；实际 ray 中如果原 visible volcano h/arc/core修正存在，另记录原状态，**不能重用旧最终 macro 值去计算本次实际新地貌**。旧centerBase并非H0/native完整地貌或现实海平面。

## 3. 真实源预调查与样点冻结

先运行独立现有旧核 NativeHillSurvey.java，从固定 macro-grid-native.tsv 的两seed全部 OLD_REFERENCE 整数点读取坐标（不以fixture数值冒充权威），用实际 rawMacro 与有限thread-owned Session 取合法Geometry，命令：

    TW009/toolchain/jdk21/bin/java --source 21 -cp pilot-root/clean/classes tw-style001/b2a/design/NativeHillSurvey.java pilot-root/payload/fixtures/macro-grid-native.tsv

真实 exit0、stderr空，stdout保留；共48点（Gold25/seed42 23），可见11个正hill witness（Gold6/seed42 5）、其他37个零。以下选择强正、部分门控、山地负控制，以及既有海洋/火山语义反例作为固定目的样点；这不是无偏世界分布抽样，不能用该比例代替全世界统计。样点在候选实现测试前冻结，不按候选效果改位置。两seed，6个7×7 p=1窗口（含中心及±3格，z-major，294点）：

| 黄金seed 6542668978087074185 / seed42 |中心(x,z)|旧hillProvince/relief、centerBaseY|目的|
|---|---|---|---|
|Gold|(8192,-11264)|1/20，138.47537401943222，coastGate0|强正项、恒定偏移反例|
|Gold|(-18432,21504)|0.503721520922411/10.07443041844822，195.04801048065696，coastGate0|部分门控/渐变|
|Gold|(20480,-8192)|0/0，376.5362357025538，mountainEnvelope310.774221，coastGate0|原高山未被丘陵倍率修改|
|42|(-23040,-10752)|1/20，105.05199220611404，coastGate0|独立强正项|
|42|(-15360,-18432)|0.03902565872374998/.7805131744749997，100.17612040632002，coastGate0|独立小量门控/渐变|
|42|(12288,-10752)|0/0，338.1526706248281，mountainEnvelope245.169094，coastGate0|独立高山不变|

为让部分门控观察不局限于7格，在每个partial中心分别追加 X轴/Z轴 offsets {-192,-128,-64,0,64,128,192} 共13点，中心已经采样，故各新增12点（p=64粗诊断，不当作逐block连续性或实际水流）。同时追加两个固定反例：
- Gold(-11264,-20480)：land0/hill0、center4.830230674，应完全无变更。
- seed42(7680,-7680)：hillProvince0.00286724213754713，hillRelief .0573448427509427，land代理0.917931，centerBase9.929079279785512、原最终macro20.918304093089176（存在原火山贡献）。这是**地壳land代理与实际地貌海参考不一致的真实反例**；即便hill>0，不能称“陆地高度”。只输出条件非火山响应及原始macro状态，水仍未知。不能强行把它排除使“只有陆地变化”成立。

总数320真绝对点（294+24+2），两个seed。独立审核者另预先读原核海岸反例 (Gold −4608,−22272 / seed42 7168,−8192)，其实际hill>0且coastGate>0（报告分别 hill2.9646924105993/cg .54186546493、hill5.173739985995/cg .302323027642）；它们属于独立额外对抗验证，不替换作者320固定点、不虚报本文原调查已直接复跑这两个点。实际样区未出现预期就记录反例/HOLD，不扩大固定范围，不重新选择“更好看”样点。

## 4. 精确验收与连续性

- 真owner/source/point与旧 actual 原输出均匹配；legacy scale=1 Components base、tect、detail、coastGate、coastRelief、uncappedY、queryWithoutVisibleVolcanoY 全字段逐bit；其余所有旧 rawMacro 默认行为、源版本、原Geometry、旧输入输出都不应发生变化。旧门禁按影响选择真实复测，保留旧失败，不重写S1b1/H0或B1锚；没有重跑的项目标UNVERIFIED。
- 正候选原hillRelief h，候选项为0.75h；每个点验证有限值，理论 tectRel变化 −0.25h（允许原多步浮点舍入8–32 ULP的端点/差额预算，实际阈值独立审查预先固定，严禁为凑结果调大）。当两次coastGate均0，真实centerBase响应−0.25h；强正两中心应减少5，partial两中心应减少约2.518607604612055和.1951282936187499。零hill项所有字段位级完全相同。coastGate非零或跨门控时，原coastRelief按相同原公式重算，检查总差=−.25h + actual海岸细节差（误差正文注明），不强制预设海岸净下降符号。若观察到副作用，应如实保留（是继续集成风险）。
- p1每窗四邻边统计：base梯度、候选梯度、响应梯度、hillProvince/relief的现有变化；当两端均无海岸变化时，响应增量差理论=−.25*(h_j−h_i)，校验与数值按位/误差。粗transect列同理。报告原/新局部relief,max邻坡及差值范围；恒定−5偏移并不代表坡度、形态或相对高差改善。源本身的边界可能不是数学全局连续，不能声称新增1D复制就解决裂缝。不得跳过失败梯度数据或用全局平滑修补。样窗/跨点不同owner计算的共享坐标应 rawbit一致；同配置/线程所有权/反序一致；实际错误world/point/revision解释拒绝。
- 源码旧默认共享路径需保持MacroHeight.complete、guardedCenter、climateNode的原行为；候选结果不会被这些生产调用消费，此处特意避免对真实河流/气候破坏。后续若批准真实style integration，必须从同一个完整配置和authority将 geology→common kernel→MacroHeight（包括重新算VolcanicCore）→MacroGrid4→H0统一，更新缓存规则/源版本，真实水文路由按同一新bed/revision重算并与H1核对；气候native support同源，不能继续使用同一旧cache。生产集成必须独立完整审查。
- 性能只在本seed/限定320点真实采样条件下记录诊断耗时（需要正式性能比较按用户要求仅Gold一轮）；没有新全局map/cache/第二次raw采样、O(1)单值运算。不得为几格位移作用增加通用配置框架或复杂优化。没有Minecraft FULL/实际地形视觉、实际生态、材料、可玩测试，不宣传成产品改进评分。
- 任何旧默认bit变化、假权威、支持不足、数据丢失或架构范围扩大立即HOLD/回滚。独立审查者以真实Sample复测并构造掩码零、partial、正、火山、coast反例。若参数仅表现常量偏移，研发结论“机制可控但实际形态改善未经证明”，不继续机制膨胀。B2a完成后优先把成熟候选交给电脑，推进可玩V2.0主线/实际H1与最小集成，而非继续单柱或微弱参数研究。
