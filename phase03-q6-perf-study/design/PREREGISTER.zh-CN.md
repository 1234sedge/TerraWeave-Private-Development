# P0 / Q6 性能前置｜单轮单种子，现有H0调用路径对比

固定A′原核心6618dd4fe242617b7a76853925d4ec779fb42d2c、I2已验5be865a153ef724e06a98d506b1e24d9dd133af9。Q6a手机MC工具链HOLD，电脑Q6独立。只验证原纯Java H0调用热点，不运行Minecraft、不改变生成规则/旧源、不添加缓存/线程/算法、不重复多轮性能实验。

## 1. 原源码真实路径和根因

- TectonicContext.java 243–250：private macroHeight(Point,Scratch)唯一调用MacroGrid4.sample及实际world→model坐标；public macroHeight(Point)每次 `new PlateGeometry.Scratch(world.seed())`，原 macroHeightAll(points)一次冻结点list、建一个Scratch并串行读所有列。A是原stateless/freshScratch调用，B是原有同owner session调用，不修改算法。
- TectonicContext.java 257–278：Session构造一个Scratch并绑定创建线程；active检查当前线程、close将scratch置null，旧world的调用不能借他owner；禁止跨线程复用和永久owner。
- PlateGeometry.java 76–145：Scratch已有多个deterministic memo，细格、continent、motion、一个窗口、hotspot和MacroGrid4 Memo。`macroGridOwner`在首合法macro请求绑定完整WorldKey并拒绝错误world；合法同owner第二次 drift query 使用容量32/引用预算192的缓存bank。此为既有加速，不是本轮新增权威。MacroGrid4 Memo容量1024 nodes/16 tile slots，未知结果不写缓存；exact aligned/candidate interpolation source authority保持。VolcanicMemo既有owner缓存。实际P0一旦在定域同owner reuse，可复用旧原地质源/邻接节点，减少每列重建窗口及Scratch反复分配；实际热点待JFR，不以源码猜测当已测。
- SurfaceContract.samplePriors(profile,columns)使用原macroHeightAll（冻结绝对坐标，单批Scratch）生成MacroPrior；InitialSurfaceH0.generate与SurfaceContract.discretize完整校验revision/world/point，输出真实H0及水UNKNOWN。A/B/C各路都使用同真实公共MacroGrid4+H0，不采用rawMacro。C原批处理以每chunk实际端到端时长参与同一轮比较；不得把4整块耗时外推为1024列延迟分布。
- I2固定相邻四chunks已实际比较冷/热/逆序/并发；Golden reference同源1024列基准由I2作者确定性TSV冻结（全部文件SHA a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208）。已有语义证据，不重复I2大窗或新种子。A/B/C须在实际测量逐列再次核冻结值，性能不得抵消不一致。

## 2. 预登记一个真实JVM/JFR实验

固定GOLD 6542668978087074185、legacy reference WorldKey，原I2测试profile -64..319、sea参考63、H0(160,64,304), epoch0。4个完整相邻16×16 chunks：cx511/512,cz−705/−704，共1024唯一绝对列，每arm各读一次，统一localZ外层、localX内层。无B2b候选、无其他种子/窗。旧模式与原冻结I2逐位一致。整个过程单Java21 JVM+一次JFR，固定warm-up（32列/arm，取既有固定窗口点并排除，不增加warmup）；不另开进程做第二轮性能。

A：同一不可变ctx的原stateless macroHeight每列新Scratch，接原MacroPrior→InitialSurfaceH0.generate→原discretize，收完1024列。B：每个真实chunk建一个原TectonicContext.Session，在同一线程流式读256列，同样进入原MacroPrior→H0.generate→原discretize，每chunk close。C：原SurfaceContract.samplePriors(profile,chunkColumns)→真实macroHeightAll，每chunk一次原Scratch批取后同H0.generate和discretize；不是伪造每列timing。四chunk固定顺序，ABC/BCA/CAB/ACB交错，三个arm均每实际chunk一次完整256，减少单向时间顺序误差；明确同JVM warmup仍不能清除JIT/OS/cache状态不同带来的全部偏差。统一计时边界/样本消费、输出校验不入每列timing但整块边界须明确；B owner open/close应计入整块cost，A per-column Scratch隐含在采样cost。三路径采用相同准备/精确校验规则。不得把每个arm总时间除以1024并称尾延迟。

- A/B每列 wall ns P50/P95/P99按各实测n=1024，C仅整块端到端时长n=4；A/B的逐列百分位用nearest-rank ceil(p*n)或明确等价定义。记录完整原始样本/时间，不剔除首列、慢样本或GC；首列冷度作为真实路径表现，warm-up一律排除。4个chunk wall时长逐项和总额；n=4不能用作可靠chunk-tail分布估计。
- ThreadMXBean CPU时间、HotSpot ThreadAllocatedBytes（支持才读取）在每arm每chunk完整调用范围测实际累计，分别汇总，记录方法及计量单位。若拿不到 exact 分配，仅报告JFR allocation sample估计，不能混称精确byte。整JVM峰值RSS/heap/GC可能包括三arm/JIT/JFR/warmup，标进程级，不挪作B独享。GC累计或事件按实际phase归属能力标注。
- 原JDK实际已确认 Temurin 21.0.13.1+2，bin/jfr和javac、jcmd存在，`jfr --help`实际成功。一次 real JFR settings=profile；保存命令、记录文件或必要压缩证据、meta/summary、jdk.ExecutionSample、ObjectAllocationSample等实际事件。若有phase marker或真实时间边界可按A/B/C区分，否则只报告合并热点，不能猜各arm热点。JFR sampling不是精确调用计数；极少样本应报告低证据，不抬为性能收益百分比。报告JFR本身可能有额外开销、测时线程CPU不含所有JVM线程。
- 资源约束：有界heap、单线程执行，本轮一次不强制GC、不扩大数据、遇失败/时间/资源限制保留失败日志与UNVERIFIED。不能为性能数字关闭原owner验证或采用非原source。不得启动Minecraft，也不借P0给真实TPS/MSPT/区块生成/整体FPS或验收打分。

## 3. 真正通过门及解释限制

1. 全1024列每arm同完整WorldKey/profile/revision/column/MacroGrid mode/源值/H0/raw double bits/WholeBlocks first-free+highest（如果读取）与I2 frozen oracle逐位一致，真实水UNKNOWN。没有跨域/线程缓存，B在每真实chunk close。真实统计数与固定样本一致，失败/未完成不能跳过。没有修改任何源。只比较已有调用策略。
2. A/B/C固定且各一次测量，一JVM/JFR，原输入顺序与计量列可重现。真实P50/P95/P99、总wall、CPU、可获分配及GC/JFR热点有证据；不以JIT/缓存热度作为解释性实证除非记录支持。不能把单一紧邻地形窗的结果泛化到所有地形、超远展布、线程并发、服务器Q6；性能改进只说明此场景的现有reuse路径实际耗时差异。
3. 审查特别核对公平性：A/B/C同profile/同几何入口/同列集，未给B改算法/跳检查；若测时区间还包括对照/序列化，要如实命名。B低延迟主要可能来自减少重复cache cold，但缓存warm度、JIT顺序、GC和处理器调度同时影响实际结果，JFR只提供真实采样热点。未做多轮独立基准，不能报告稳定的全局提升百分比。C同轮真实端到端n=4，不得用其除256冒称真实每列延迟尾分布。
4. 本轮完成后给电脑Q6建议：若实证一致且B有限owner降低重复工作，真实适配优先复用每generation owner/每合法范围的一次既有session或batch，避免每体素或每列创建新上下文，继续防跨线程/维度、严格关闭。**实际Q6 owner/writer 生命周期仍需在电脑本机固定SDK的源码及真实运行确认**。不引新全局cache或常驻owner。实际游戏性能要由后续真实区块一次固定种子性能测试验证；本轮只提供前置热点方向，不重复电脑实际试验。

## 4. 源与前置事实指纹

TectonicContext.java SHA f3778d8a9e99f0693dc1d757282f687330f15b01fdea5341d2060d707d3bdbce，PlateGeometry.java 0633fbbabc90dec0a4bd13fb4afc279ec450209d8e5b9d0b08693fb67abf58ed，MacroGrid4.java 54984686be433012fd92a624645f1a2984f81490512d3e4dc41ba8eedcc570c5，VolcanicMemo.java 103a074dcc4d7c84218843ee66f946d1685edde0b5e8cb96731d369f05f34f97，InitialSurfaceH0.java 0de8a9eab60a4dd04b029f8d0336df41b7ed72ca985972f1b6f1275b644497eb，SurfaceContract.java 1aa8a81d4c12b44f3a9f09d6d6a0750c55225907f433d2369d1b5426fdc7fcb3。前置实际SHA清单另列。设计者只读既有源及JDK/jfr工具可用性，未再运行性能采样；真正一次性能由作者，独审核原样本、完整实际日志与统计/JFR，不重复性能run。停止本设计写入。
