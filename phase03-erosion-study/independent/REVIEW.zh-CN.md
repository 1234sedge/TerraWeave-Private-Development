# S1-E1 R1 独立验收
**PASS_MODEL_ASSUMED_PROVISIONAL_HOLD。** 只证明原真实H0上明确假设的有限固体活动层可以用原守恒核搬运，绝不是自然侵蚀/水蚀、实际岩层/土壤、最终Hn或游戏地形。真实陆海/水/材料权威仍UNKNOWN，生产和正式发布HOLD。

## 源与边界审查
原LandResidual/FaceTopology/EpochSettlement实际源读：旧四邻共享面几何、明确mobile volume、固定bedrock datum、供体限库存、双端CFL<=.5、材料/几何守恒已具完整原算法。MODEL_ASSUMED必须PROVISIONAL_NO_PUBLISH，即使显式假设sealed；EpochSettlement.prepare只允许VALIDATED_CLOSED，本次不会发布。E1仅复用原核，不建第二套搬运、不使用H3 D8汇流或人工假设水量、不叠视觉平滑。原H0提供真实数值固体顶（旧worldZ命名实为竖直投影），人工层厚度H和人工B=H0−H只用于假设材料试验，不证明天然bedrock；海参考datum63不等于实际海/陆。
候选Scope绑定实际AirReferenceScope、完整revision/grid，scenario显式MODEL_ASSUMED参数、拓扑和owner(floorDiv绝对x,z,16)，不接受外部裸Cell/Face/Result或旧输出反馈，重复纯重跑不表示跨trial累积或耐久结算。OPEN/UNKNOWN旧内部计算仍可留诊断，但HOLD_INCOMPLETE_BOUNDARY，next.declaredClosed=false，真实外界不能宣称已封闭。未知stock与真实不适用H0清楚拒绝/UNKNOWN。

## 真实独审发现并修复精确datum缺陷
初版adapter da2f814a…在真实Gold一格(20466,9200)，top=0x1.0b171c61e35d3p6，厚度取rounded(top−min)=0x1.058b8e30f1aeap7，double比较允许，但原Cell的exact B=-64.0000000000000142108547152020037174224853515625 < profile -64，错误发MODEL_ASSUMED_PROVISIONAL。独审初版实际exit1（evidence/datum-initial.*，stdoutSHA b5d9a7ab0bfdd0d985103240d91602080243a074e2269b230734693dec13f246）。发作者唯一修复：adapter R1使用exact BigDecimal(top)−BigDecimal(thickness)比较真实profile min，并检查输出exact surface datum；原LandResidual不改。R1实际同点拒绝且无diag，下一浮点厚度Math.nextDown(H)合法，实证前后exit1→0。另增加安全ASCII scenarioID与profile/producer长度前缀，完整身份并非字符串拼碰。原失败记录保留，未修改旧oracle。
另：独审真实(0,0)H0低于sea reference仍仅在明确假设LAND条件可诊断，不推断实际陆海；同一真实坐标窄profile(min0)实际H0 UNREPRESENTABLE_DATUM，返回UNKNOWN_SOURCE/无diag。不会把缺测层高当0。

## 实际独立验收
固定R1两源 E1AssumedSlopeTransport.java 5d897b755967eb0557d26085f20519997aa5df22ada90cb425487c928c4a9da7；E1SlopeTransportActualGate.java 16d1b286efb1f6dd553c8bb352dd0e0497d18296d54d7e318543d1923e14f918。
独立javac --release21最终fresh实编，8作者新增class逐位同；R1独审9个class与最终重编逐位同；唯一独审runtime468 class、全部65，固定105源码/43fixture/456原class逐SHA未变。最终作者706实际点、4场景、19028检查/10非法拒绝，独立复跑stdout与TSV原档完全同（作者实证TSV SHA1a3cde30466e6fbe0671b702f38faf0f91541e1bace81ecaec64c85c7a91d459）。
独立真H0两seed四网共876列：Gold9 (20860,-9604)、42盆25(-9308,-6128)，另Gold7(20464,9200)与盆11(-9302,-6119)，不复用H3水量或D8；α=.125/ref1/四邻mobility1、明确封闭假设。独立数学Fraction oracle由已固定真实H0高度（SHA659da022ae821093298a57250f0f552f9503cb98be52a7e5d547c68df86750e6）计算物理edge几何高差、原方向、理想比例库存限额。随后独立原LandResidual实跑标准厚1、薄1/32、零层、零α，3296实际正转移边；数学理想与原核2795边逐位同，最大绝对误差5.55112e−17 world³。初版数学oracle用5e−15相对阈误拒5个薄层极小边（2.36–2.60e−18绝对，max371小边ULP）；保留失败，说明原精确库存末边向下修正的stock量级误差，按明确8*ulp(stock)+4*ulp(edge)对理想参考做有理容差，但真实原核1728个供体exact累计全部不超原stock；候选仍必须逐位匹配固定原核的实际transfer，而非只有近似相合。
最终EA/DA×forward/reverse 四模式各真实exit0，82,838检查/108非法、22条件诊断、8开/未知界HOLD、5UNKNOWN、9FAILED、66原EpochSettlement拒绝、8并发同scope纯重放。stdout四份 SHA6f787ecdc526524ece8ff23c2c2bcea621b77848f3e9278049a0c65e89492a7f；最终两源fresh后再正向完全相同。标准/薄层所有3296转移边逐bit与独立原核实际记录一致；零层、零α、零mobility无移动。逐项核真实H0不变、Stock.MODEL_ASSUMED标签始终保持、所有cell面积/owner、所有共享face一次、exact净量/stock/固定B/ΣareaY、每owner签名收支、跨ownerreceipt不重复应用、模拟datum边界及CFL<=.5。实际错/缺/重复packet、过期manifest、把provisional next送进旧出版门都被拒绝，不会借“研究”升格为生产状态。极大alpha/厚度failed、空/负/NaN/Inf/错误ID/foreign world/profile/revision/pitch/grid/缺源严格拒。旧模型水UNKNOWN无水头。

## 有限真实条件形态，不是新地貌质量
真实标准厚1：Gold9 144条移动、10.75683945764 world³、18跨owner、81原stock守恒、CFL=.5、最大位移.253837873g；42盆25 1200条、123.6757464388 world³、50跨owner、625原stock守恒、CFL=.5，最大位移.956664299g。薄层1/32 Gold总2.5、42总18.83996051925，主要库存限制，不继续修改材料参数。实际独立作者TSV按线性分位P95，Gold邻边43.10337→41.80201°、>40° 20→14但60边增坡，3整数floor变化，内距2最大位移只有.03296186g（边界影响占大）；42 P9569.01355→65.97420°，>40°375→337但269边增坡，88整数floor变化，内距2max .9566643。作者nearest-rank P95口径略不同，趋势一致。原数据从H3真实地形重新计算，不挑好看、不能宣称全局减坡、真实西欧、河蚀或正式可玩。假设LAND/厚度/alpha等未获天然物理标定，不因此增加生产工程/地貌分。

## 旧回归与停写
原LandCouplingRisk实际146检查、exit0、stdout原锁逐字节相同；原Slice03Gate threads实际exit0、一胜一拒epoch1，调度winner与旧stdout顺序相反但不违反原验收（不声称stdout bitexact）。只写独立threads测试目录，无改旧checkpoint。作者gate首投影断言失败如实保留；修订仅对Evidence.netVolume投影用1e−12容差，exact ΣsignedVolume=0、exact stock同、CFL<=.5断言不变，原solver同样使用投影容差，非放宽权威；独审一直用精确库存、不以投影代替。
未执行新版真实Minecraft/FULL、性能、全部历史47+28及所有H1–H4旧门；原类未变并非替代实际游戏验收。没有自然材料、时间步、水蚀或可玩终端证明。E1有限桥接通过后应优先实际Minecraft/真实地质材料权威，不继续堆人工模拟。独审停止写入，不改生产、协议、远程、不发布JAR。
