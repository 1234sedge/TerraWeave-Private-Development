# TerraWeave A′ Phase03 OB2｜隔离暖相凝结/参考焓守恒实施回执
**状态：CONDITIONAL_WARM_PHASE_EXPERIMENT；HOLD研究、未经游戏接入。不代表真实气候、凝结速率、自然云雨、地表水补给或完整机械能。** 父任务授权继续局地底层研究；仅在新实验目录写入两个Java文件和证据。原S2b3d.2a、OB1、主线及正式协议未改，未推远程。

## 1. 来源与权威边界
- 冻结S2b3d.2a源锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。实际重哈希105源、43夹具、456旧预编译class全部吻合（baseline-rehash.stdout/exit0）。OB1原型SHA024a95584c2bbef9bb533cc6f1b8f5a1822eceb15e1866015459352837355c45，自测SHA32c046611e9c8d2ed4b1353c19f00006eb1fbcf1888c26a5fe180100b7bf7dea及四历史stdout均吻合；独立OB1候选8个类清单逐一OK（ob1-class-rehash.stdout）。本次作者没有重编旧工程或重跑47+28旧地理门，不冒充新回归。
- OB2单一Scope内部持有OB1 Scope：prepare由真正AirReferenceScope调用已冻结LocalThermalPilot的canonical 16步结果，或再执行本Scope显式OB1输入、只接受其合法CONDITIONAL回执。不给调用者提交公开State或外来OB1 Result的路径。私有Input包含实际原H0/TOA父收据和可选自己的OB1回执；跨Scope即使同世界及revision也拒绝。合法OB1否定或缺值不会被当作canonical默认值。
- 4个实际锚：高(20864,-9600)和低(21888,-9600)的真实1m canonical 86400s，以及相同地点各自合法OB1（进口40kg/m²、q=.02、305K；旧团出口20kg/m²）。唯一两地点、黄金种子6542668978087074185；不连接相隔1024格的柱。不新增气候生成owner。
- 未修改表面自由水、H0 UNKNOWN、皮肤温度、上层干/汽库存、时间、辐射或原地理状态；结果为单次条件边界冲量，既不是新的一日时序也不声称自然冷却强迫。

## 2. 计算合同
输入Q≥0 J/m²为明确外界移出参考焓的单次冷却量，非辐射预测；空Optional为UNKNOWN_INPUT而非0。非法负值、NaN/Inf、缺对象或foreign token拒绝。初始低层干气D固定，低层总水W=旧v，初始悬浮液0。悬浮液体积忽略、全重由有效柱质量支持，地表和上层不变。柱压p_s及质量中点p_mid由固定D+W及不变上层质量得出并核对旧值，保留旧p精确值。无动能、势能、机械功或实际气流动力。
- 沿用原Profile cpd=1005、cpv=1850、液态cp=4180、Lv=2500000及T_ref=273.15K。H*=H_旧−Q。
- 只调用原WarmSaturationCapacity.assess（液态参考、更新前固定p_s、D）取饱和汽容量。v(T)=min(W,cap(T))，l=W−v。H_eq(T)=[D cpd+v cpv+l cp_l](T−T_ref)+Lv v。
- 全汽反解仍明确低于容量则直接未饱和；近相界原核AT_OR_NUMERIC_BOUNDARY则UNKNOWN。否则在[T_ref,T_旧]以内最多64步二分H_eq单调根。原总水W在新T必须明确高于容量且实际新v必须在数值容量边界；液态量须明确正。全汽假想T冷于273.15不提前拒绝可能合法的凝结暖根。
- 最终严格T>273.15K，冷域及精确下端冰液歧义拒绝。极小正Q无法表示真实降温/减焓时拒绝，不能输出伪零变化。Q=0精确复用原未饱和低层值。
- H中汽潜热已计入库存；凝结减少v、液态容量增加，求根内自动体现，不再额外添加“潜热升温”项。l仅留在空气有限库存，不落雨、不进入地表、无冻结/混相。温跃变、机械混合动力和真实相变时间常数都不在本实验。
- 原T_ref常数private，隔离原型显式使用相同273.15用于研究，未来正式接入须统一契约，不能长期重复物理owner。

## 3. 实际命令和结果
工作目录 <repository-root>；JDK Temurin21.0.13.1，未安装新工具。
```sh
D=phase03-condensation-study/experiment
J=TW009/toolchain/jdk21/bin
CP=phase03-open-study/experiment/classes:pilot-root/clean/classes
"$J/javac" --release 21 -cp "$CP" -d "$D/classes" "$D/src/tw/experiment/WarmCondensationExperiment.java" "$D/src/tw/experiment/WarmCondensationActualGate.java"
"$J/java" -ea -cp "$D/classes:$CP" tw.experiment.WarmCondensationActualGate forward
"$J/java" -ea -cp "$D/classes:$CP" tw.experiment.WarmCondensationActualGate reverse
"$J/java" -da -cp "$D/classes:$CP" tw.experiment.WarmCondensationActualGate forward
"$J/java" -da -cp "$D/classes:$CP" tw.experiment.WarmCondensationActualGate reverse
python "$D/fixture-expected.py" phase03-open-study/experiment/forward.stdout
```
编译及以上运行都真实exit0，四模式各682检查、24接受（4锚×6）、24 UNKNOWN（4锚×6）及9非法拒绝；包含每个锚16次四线程同token精确回放、两种不同OB1上游拒绝回执不入OB2。没有作者测试失败。四份stdout完全相同SHA256 397053237e8143001e650585ee5a5f48599f0f52b20bf86ead7cba75fef0e1c1；stderr空。最大余额：干气、总水、全柱/中点压力数值0；参考焓2.60770320892334e−8 J/m²；实际饱和求根最大49次二分。实施者自测非独立审查。
- 原型Java SHA256 4f1c988603dd50e99a1c0badb1888d169e476f39f202ea07b47243d1c37a1d24。
- 作者门Java SHA256 fc778ff5b7d62ab0e36d903f863690437a5bb99f36ec801cb2082a361b255399。
- classes.sha256（新13个类含门）SHA256 1088b4b1a10ad3f0a0e492dfb943f5e4066b5aaf9dfef416c4ba3c201df92a8b。
- canonical的预期数值由设计Agent Decimal90已给出；OB1两个锚在作者门编写前从冻结历史OB1实际十六进制数值作独立Decimal90公式运算。可复现的fixture-expected.py只读冻结OB1父stdout，不引用OB2输出或代码，按已声明相同饱和公式做测试方程；所有结果与作者门固定值在断言容差内。不是另一运行时饱和核，也不冒充独审Agent的独立验收。

### 四个实际锚的Q=8e6 J/m²（单次试验条件）
| 锚 | T旧K | T新K | 悬浮液kg/m² | p_surface旧=新Pa |
|---|---:|---:|---:|---:|
| 高canonical | 291.715293691 | 276.156678508 | .156094115685 | 83321.9180605 |
| 低canonical | 289.064883665 | 277.301291776 | .846991613432 | 85031.3994241 |
| 高合法OB1 | 292.780367641 | 278.336981156 | .255664173957 | 83518.0510605 |
| 低合法OB1 | 290.314134980 | 279.315795733 | .911409079842 | 85227.5324241 |

Q4e6四锚未饱和；Q6.5e6高两锚未饱和、低两锚已形成悬浮液；Q8e6低canonical全汽假想T已低于273.15而耦合液相根仍暖、正确接受；Q10e6四锚均为暖饱和。另每锚在严格暖域下端能量差的内侧1000 J/m²仍可解，在精确边界及其外侧拒绝。Q15e6四锚均无暖根。依据原WarmSaturationCapacity在独立全汽反解上先挑选AT数值边界（不查询OB2结果来挑负例），四锚均返回UNKNOWN，不作相变硬判。正极微量Q无法实际表示减焓时、缺Q时以及非法输入均未给数值状态。

## 4. 限制与归档
实际地理输入仍仅所列两柱；热力条件为批准的有限研究近似。未计算降水、真实凝结核、冻结、沉降、蒸发、风速、扩散、气压做功或机械总能量；不等于国家/全球气候、不代表自然温压或实际2m天气。独立审查由其他Agent实际复现；通过本有限语义亦仍HOLD，不宣游戏可安装。原工程回滚仅不采用此隔离目录，保留正式原代码及测试证据。本次没有改变全项目评分的实证，不编造视觉/真实性/性能加分。下一步需正式独立核对相变全库存与实际水文去向合同，扩大地理机制和主线接入需负责人批准。作者提交此报告后停写。
