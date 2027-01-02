# TerraWeave A′ Phase03 开边界湿空气账｜隔离试验实施回执
**状态：CONDITIONAL_OPEN_BOUNDARY_EXPERIMENT；研究HOLD，不是正式源码接入、自然蒸发/凝结、气候时步、真实天气或Minecraft验收。** 用户批准继续底层研究，本实验仅在本地phase03-open-study/experiment新增隔离代码，既有105源不动，未推远程。只模拟一个已解有限柱的单次边界库存/参考焓更新，不连接相距1024格的两点，不冒充相邻柱空气运输或实际自然地貌机制。

## 来源和单一权威
- 冻结 S2b3d.2a 原锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；实际重哈希105个原Java、43个fixture、456个预编译class均匹配锁（baseline-rehash.stdout）。本次没有新建旧工程构建，不将重哈希当成新编译或全回归。
- LocalThermalPilot.java 813049882fb22fe20448d4f55678942737db99c6d9873686fa6e480b51136625；LocalThermalPilotActualGate.java 8c065da355f88d9d87ca0cee74d4108100ee3b52045b34dfbcaded51df00d338。
- 过去试点4模式各1752检查、13拒绝的历史回执来自 pilot-stage/replay.stdout；非本次重跑。新实际测试每轮从同一AirReferenceScope取得原高/低H0、真实TOA开出canonical 16步结果（86400秒）；只从该私有Result取低层干气、气态水、温度、参考焓和上层质量，使用真实原source身份，不读历史TSV冒充实际源；所有量化焓假设沿用原PilotProfile-v1。
- 自己的Scope内部取得实际 canonical Result 后才签发不可由调用者伪造的Input；另一Scope同WorldKey也不能消费。prepare/Result类型不承诺实际新气候。H0水状态仍UNKNOWN，皮肤/自由水/上层质量/TOA和时钟均未被更改。

## 数据契约与账
输入各为显式Optional：进口总湿空气kg/m²、进口水汽质量分数q∈[0,1)、入口K、出口总湿空气kg/m²。缺必要值UNKNOWN；显式进口0可省无关入口q和T。无自由构造结果/初态；非法字段或跨Scope拒绝；非有限或不在暖域库存等返回UNKNOWN_MODEL_LIMIT且无输出数值。出口旧团统一取旧低层q/T，出口严格小于旧低层总量；绝不使用同一步入口补偿旧团超额消耗。无选择性水汽注入。
出/入各分量d=m−mq、v=mq；先旧库存扣除出口（残量必须可表示且不能被舍入吞掉正输运），再加入入口（正量必须可表示为增加）。E(d,v,T)=(d cpd+v cpv)(T−273.15)+Lv v；出/入口参考焓各随相同质量只结算一次。合并E_new=E_old−E_out+E_in；反解T时使用数学等价的两团显热和避免latent cancellation，仍独立审查完整E变化。正参考焓转移不能完全舍去，净同团互抵为合法零变化。压强由原固定p_top和上/低层质量求得。按实际可见面库存守恒，单柱面积为1m²，未推导三维速度或压强功、动力/位能总能量。
入口若存在，旧WarmSaturationCapacity按**旧接收端surface压力**检查入口q、T；这仅声明试验判据，未测得真实上游压力。终态再次使用旧surface压力语义对应的暖容量检查（以更新后的p_surface计算），既不另写饱和公式，也不转化超饱和为降水；0–35℃、50–110kPa以及明确未超过容量的范围。超域拒绝整个边界结算。
零进出精确复用父结果低层状态6个double。Scope不保存新全局环境。旧源码中的Tref为private，隔离实验显式延用273.15常数；未来正式接入需统一数据契约/版本，不能保留两套长期物理owner。

## 实际执行
工作目录 <repository-root>（可移植相对命令）：
```sh
D=phase03-open-study/experiment
J=TW009/toolchain/jdk21/bin # Temurin Java21.0.13.1
CP=pilot-root/clean/classes
"$J/javac" --release 21 -cp "$CP" -d "$D/classes" "$D/src/tw/experiment/OpenBoundaryExperiment.java" "$D/src/tw/experiment/OpenBoundaryActualGate.java"
"$J/java" -ea -cp "$D/classes:$CP" tw.experiment.OpenBoundaryActualGate forward
"$J/java" -ea -cp "$D/classes:$CP" tw.experiment.OpenBoundaryActualGate reverse
"$J/java" -da -cp "$D/classes:$CP" tw.experiment.OpenBoundaryActualGate forward
"$J/java" -da -cp "$D/classes:$CP" tw.experiment.OpenBoundaryActualGate reverse
python "$D/negative-fixture-witness.py" "$D/forward.stdout"
```
各命令最终exit0。四模式分别339真实断言、12接受（每点6种）、26 UNKNOWN（每点13种）、13非法拒绝，另包含每点16次四线程同token准确重放断言；四模式stdout完整SHA256均16647245cc118de5faa787ee83c27b4264b6771fd081bdc30645639ea6a0a0c4。测试实现者自测，不冒充独审。独立审查另有Agent。
- 原型源码 SHA256 024a95584c2bbef9bb533cc6f1b8f5a1822eceb15e1866015459352837355c45。
- 实施自测源码 SHA256 32c046611e9c8d2ed4b1353c19f00006eb1fbcf1888c26a5fe180100b7bf7dea。
- 最大绝对残差：干气5.68434e−14 kg/m²，水汽2.22045e−16 kg/m²，总湿气5.68434e−14 kg/m²，参考焓1.37370e−8 J/m²，柱压1.04592e−11 Pa。
- 净相同组成/温度各25kg/m²进出，高低两点温、压与参考焓均精确等于旧；纯出口50kg/m²保持旧q/T、压降490.3325Pa；无水汽干冷入口20kg/m² Tref参考焓0，显热温度依库存容量降低。暖湿进团40kg/m² q=.02,T=305K、旧团出20kg/m²：
  - 高点旧Ta=291.715293691K、ps=83321.9180605Pa；末Ta=292.780367641K、ps=83518.0510605Pa、水汽2.90577826766→3.58577826766kg/m²。
  - 低点旧Ta=289.064883665K、ps=85031.3994241Pa；末Ta=290.314134980K、ps=85227.5324241Pa、水汽3.82909943320→4.47440310798kg/m²。
- 正微量舍入吞入、超库存、极端输入、低层压力/暖容量越界及必要字段缺失都没有有效新状态。

## 真实失败与改正（未放宽测试）
首版自测在“最终混合容量超限”负例中使用1500kg/m²、305K、q=.03的进口。高点实际终态仍低于容量，故正确接受、测试预期错误、exit1。初版测试源码和完整stdout/stderr/exit原样保存在failed-fixture/；未改实现迁就断言。利用原实际锚十六进制double做Decimal80计算的独立见证（negative-fixture-witness.py/.stdout/.exit），并用原既有 WarmSaturationCapacity 在最终自测分别验进口低于容量与混合终态高于容量，选两点均有效的新负例q=.034，其他条件不变：

| 位置 | q | 旧接收端入口模型RH | 混合终态模型RH | 预计混合K | 预计p Pa |
|---|---:|---:|---:|---:|---:|
| 高 | .03 | .836379115447 | .954624034907（未超限） | 301.806149076729 | 98031.893060506 |
| 低 | .03 | .853538760161 | 1.025766073876 | 301.100423178566 | 99741.374424121 |
| 高 | .034 | .945638766475 | 1.071750554417（超限） | 301.814087637514 | 98031.893060506 |
| 低 | .034 | .965040046302 | 1.149092292632（超限） | 301.110061136474 | 99741.374424121 |

上述计算为原地理锚+人工边界输入下的条件诊断非实测湿度。温压合法，两点进口均未超容量，而终态均超容量；故只针对真实容量判据拒绝。低点q=.03原反例本来就可超限，不能据高点原失败宣称所有地点同样。原失败日志不能删。

## 待验证与下一步
独立审查/Decimal80批量正负例由其他Agent完成；本回执不代其签发。只用一个黄金种子和两既定H0地点，一个瞬时库存边界，不是真实时序微物理、跨区域气流、外界气团源/汇owner或正式下雨，压力来自静力质量近似，未解完整机械能、蒸发/凝结、上层传输和地貌水量反馈。不能把所谓外部湿团直接变为自然世界湿度，不能把本函数接到真实天气或生成主线。研究阶段评分不凭旧结果随意提高，工程健康/视觉/真实底层综合分待新证据。下一步应有明确受控真实水源/外部边界权威和允许的有限区域，再提交单一正式物理数据契约与独立审查，重大路线需负责人批准。旧工程回滚 = 不采用本隔离目录；无需回滚任何旧版本。实施者在本回执提交后停止写入，等待独审。
