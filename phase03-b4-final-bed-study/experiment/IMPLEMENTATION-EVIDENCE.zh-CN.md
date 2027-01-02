# B4 最终床 Hn 上游权威资格 / HOLD

## 范围与裁决
正式任务 8303585417 替换先前拟议的坡脚研究。坡脚任务未执行新采样/计算门。B4 仅增加隔离证据入口，不写地貌、侵蚀、材料、Minecraft、存档、远端或公共API。不存在已证明可用的最终床 Hn producer；输出Hn为空，不能将已知H0、形式合法的床候选、已精确结算的人工材料库存或条件水文提升为实际Hn。PASS指此资格审计真实运行成功，不是Hn完成或正式发布通过。

- 现有原权威路径：TectonicContext/MacroGrid4 → MacroPrior → InitialSurfaceH0.generate → 候选床+独立UNKNOWN水 → SurfaceContract.discretize。原 H0 stage 仅 RESEARCH_INITIAL_SURFACE_H0；profile 也是 TEST_PROFILE_UNVERIFIED_RUNTIME。WholeBlocks 只是数值表示，不是MC方块或高度图。
- CrustBackground、LateCrust、IsostaticBase、SedimentBase 原源码只提供地壳/名义密度、厚度、形态/沉积下沉代理，不是岩性、土壤、真实物质体积或可搬运活动层库存。相关固定 M1 12行实际证据已确认材料UNKNOWN，不重跑。
- LandResidual 的 KNOWN 是调用者提供数值，并非实测物料；MODEL_ASSUMED 是研究条件；UNKNOWN 没有数值库存。E1固定706真实列的条件厚度与闭域假设产生原算法的 PROVISIONAL_NO_PUBLISH，不能发布为实际侵蚀地表。旧E1作者日志和原原型均按SHA保留引用，未重跑历史大样本。
- EpochSettlement.prepare 对当前快照、完整拓扑、配对账及迭代做数值一致性检查，不证明来源为真正自然物料、真实地貌或实际水。CheckpointStore 持久状态亦不提供物理鉴定（本轮不接触任何存储）。

这意味着 Hn 必须另有已审查的实际producer及其完整来源链，不能通过重命名CandidateRevision或自行赋值Stock来补齐。若首个游戏版本保留原版材质、矿物、洞穴，这是另一条Minecraft适配的实际验证路线；不构成当前物理活动层、岩性或最终床证据。手机Q6a未取得固定真实SDK，本轮未验证MC，明确UNVERIFIED。

## 实际新入口与八个真实列
固定原reference rule/完整WorldKey/相同datum/epoch0/Mapping(160,64,304)，仅两个固定B3域2×2 p1微窗：
- Gold 6542668978087074185：(20480,9216)及+1 X/Z；
- 42：(−9264,−6176)及+1 X/Z，包含真实VOLCANO_EXACT路径。
原 AirReferenceScope 每个有限窗真实采样一次，每模式均以固定B3 32768列的原SHA表为只读基线，只核八列真实macro mode/hex、H0 hex、候选firstFree/身份；不重新采B3大窗。原H0都可表示且同对象水UNKNOWN/head空；原AirReferenceScope.reference实际位置仍为空。
真实Gold锚 H0 0x1.0c36cee347c03p6 firstFree68；42锚 0x1.89bea0631d9p5 firstFree50。各窗四列共8，材料/活动库存/实际自然侵蚀epoch/实际水未知，所有HnHex=NA、HnEligibility=HOLD_NO_HN_PRODUCER_OR_SOURCE_STOCK。没有新Hn类型或赋值接口。

### 原数值合同反例（不是原算法缺陷）
1. 同revision+同coord、值等的caller BedCandidate 可合法转换，却不是真正owner持有的对象。
2. 同revision+同coord、合法Y+1（控制值）也可合法转换；Gold 68→69，42 50→51。只重命名producerVersion为控制用的未验证Hn标签并同步revision/epoch，同样能通过数值合同。三种都不授予真实来源。错revision、错列、错seed、不在scope内各真实拒绝；未知床仍无表示。
3. 单格闭域、显式人工stock、alpha0的纯算术控制（两seed，每个三种stock；非E1地貌重跑）：caller标为KNOWN=1时现有EpochSettlement.prepare实返VALIDATED_CLOSED/iteration1、库存守恒且零移动；同样人工厚度标MODEL_ASSUMED时PROVISIONAL_NO_PUBLISH且next/区域/转移/证据空；UNKNOWN_STOCK无库存量、UNKNOWN_NO_PUBLISH。每个均物理源UNKNOWN，Hn HOLD。这里的闭域和厚度均明确人为控制，不能认为真实土层；没有发出真实提交或持久写入。独审另有真实2×2的非零移动受控反例，有别于作者零运动单格对照。

## 验证及溯源
首次创建进程时云电脑掉线，exec-server拒绝进程；复连后确证B4目录未写入。未声称故障前运行或结果。
恢复后实际 Java21：
`TW009/toolchain/jdk21/bin/javac --release 21 -cp pilot-root/clean/classes -d phase03-b4-final-bed-study/experiment/classes phase03-b4-final-bed-study/experiment/src/tw/experiment/B4FinalBedAuthorityGate.java` exit0。
执行实际 `java -ea/-da -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp pilot-root/clean/classes:<B4 classes> tw.experiment.B4FinalBedAuthorityGate forward|reverse <B3 actual-H0.tsv> <new-output>` 四模式全exit0、各118检查/10拒绝、原始三TSV和stdout逐字节相同。拒绝数是已真实捕获的原合同非法输入，不代表Hn生产发行门存在。没有性能测试、游戏、旧全集重跑。
唯一runtime原456 class+3诊断class =459，两个classpath无同名；原105源码、43fixture、456class与OB1–4父锁检查通过，源锁清单14项真实复核一致。
- B4 gate SHA 84f911adefe4e9f06e1a5729e63695fd5c787792555c92c5530f6d6b96bb5e79
- 实际原表 SHA 34d4521ff3d488f08eaef3a376fe9f538beb4647645919a66438a91841d408c9
- 床值反例表 SHA 741c44478c00c6b9b58ca34971973f490cc8ffc4553ab1c90dcaa026cc5590c3
- stock反例表 SHA 5962e63a4eabe7fb8936b311453e2fc1176e2bab0213e8ae0f48feb969b1ebd9
- runtime.sha256 SHA ba1e20094c957e35ce693ae3913cf47f8fe3e4cc6d8efd8890b68c165a383098
- SOURCES.sha256 SHA c5996081616506bb1af73e664ccc66682509189d8c4eb47739847665e57eb413

重播 REPLAY-B4.sh 在带原105源码、43fixture、B3原actual-H0.tsv、E1 source + actual作者数据与M1原数据的归档根启动。重建原唯一runtime及B4新诊断，校验class清单后只执行八柱门及小控制，四模式比对原表；脚本bash -n已检查，作者实际执行的是上述原命令，未额外冒称完整归档重播已完成。
归档保留canonical一套TSV+四组stdout/stderr/exit及源/清单，不重复相同表或class文件。

## 最小未满足前置条件（不是新API建议书）
- 可追溯实际岩性/地表与活动层库存来源，明确量纲、完整绝对坐标、真实domain及来源revision；材料数据缺失不能填0或替代为原宏观代理。
- 若Hn拟经侵蚀沉积产生，必须有支持的材料、实际驱动与边界及完整守恒发布证据；不默认无限活动层、不从H0高度反推唯一真实物料、不把条件水量或封闭人工坡面当作自然侵蚀。
- 明确最终地表producer的可信发行和世代身份、原H0不可回写、必要下游一致性、真实MC保留原版流程与候选高程适配验证。仅到真实来源已批准并独立核验才进入实现。
- 目前正确结果是Hn HOLD，不加错误地理机制、不重做已验证的几何诊断、不要以控制函数的绿结果解除产品发布阻断。
