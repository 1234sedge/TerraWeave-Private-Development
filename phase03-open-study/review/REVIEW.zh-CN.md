# Phase03 开放边界单柱试验：独立复测回执

**结论：PASS（仅冻结条件试验合同），整项目HOLD。**

- 实际受审源SHA256：`024a95584c2bbef9bb533cc6f1b8f5a1822eceb15e1866015459352837355c45`，独立用Java21重新编译候选，与作者8项class逐字节一致（compile.exit=0,class-comparison.exit=0）。以冻结S2b3d.2a已构建类为依赖而非自行重编旧全量源码；旧源锁由根验收负责。冻结两点真实1m `MODEL_SOLVED_PILOT` day-end（16步），原H0水为UNKNOWN。每一状态13项旧数值字段与上一轮独立实证日志逐位一致。没有连接高低两点，未修改旧源码、原型源码、main、配置、存档或协议。
- 独立JavaProbe：150个案例／293显式检查（68有效、24模型限拒绝、8 UNKNOWN_INPUT、50非法参数/身份拒绝）。四组合- ea/da×forward/reverse均exit0、完整stdout SHA256 `b01f35562ede89c46a9916a8f56d4c810afa97ff53245ea065d2c38237b49195`。每点16次并发重复，32次均一致；初态及旧权威输出不改变；零传输6个输出字段位级同旧端点。错误scope、错误seed/revision、空identity、缺H0、原点坐标违规拒绝；未知输入不给结果。Input/Result构造器仅私有。注意四组合不是四套独立案例，报告只计150种。
- 独立Decimal80通过1496字段。状态最大误差：md/mv 5.304e-14 kg/m² (4 ULP)，T 2.932e-14 K (1 ULP)，p 1.393e-11 Pa (1 ULP)，H 1.536e-8 J/m² (8 ULP)；传输质量1.356e-14 kg/m² (1 ULP)，传输焓3.005e-9 J/m² (2 ULP)。由实际返回值重新组装的库存、压力、参考焓残量在许可容差内。输出零附近残量的ULP没有相对误差解释价值，按绝对误差处理，不将该数值当作能量精度或完整物理能力。
- 入口/最终容量门隔离负例（各2实际柱）：旧接收压下入口q/q_sat=1.731/1.767，终态mv/cap=0.394/0.603，仍拒绝；入口q/q_sat=.94990/.94994，终态mv/cap=1.02484/1.05913，仍拒绝。独立高精度公式确认两门各自必要，不是一个饱和反例重复。入口温度200 K且低量混合后暖域内亦拒绝。超旧库存、同时进口遮盖超量、完全提取、非表示微量和极值均拒绝。

## 仍有边界

- 本实验是明确边界冲量，不推进时钟，也不是重复应用的持久事务；不能用于实际风输送、全局气候或跨区域共享面。入口旧接收端面压是保守条件假设，不是上游已实测的热力状态。暖容量拒绝不产生凝结/降水，更不裁剪质量或自动改变地表液水。上层、地表及H0水状态冻结。
- 账目是按共同T_ref及常数cp/L_ref的参考焓；不是完整总能量闭合，缺压力功、重力/动能及实际大气动力因果。未建实际开放流域、自然蒸发强迫水源、液水输运、实际全球压温和雨量；不宣正式地貌评分或Minecraft验证。若未来进入真实边界/流域与冷暖液冰相变，必须明确时间、面积、共享边、外部库存/供给、边欠账、来源/拥有者及相变能量等合同，并经负责人批准。
- 实际 22m敏感性、非canonical时间步、其他seed和实际服务端均不在模型输出覆盖范围。错误seed仅用作拒绝对照，不能说双seed真实气候通过。未跑新的完整Gradle、FULL、NBT和真实性能；由父Agent根据研究范围记录HOLD。

## 独立复现

`evidence/independent-candidate-compile.command`、`evidence/compile.command`、4个运行 `.command/.exit/.stdout/.stderr`、`evidence/oracle.stdout/.stderr/.exit`。Python调用：

`python phase03-open-study/review/compare_probe.py phase03-open-study/review/evidence/ea-forward.stdout phase03-open-study/review/evidence`

独立Oracle基于留存质量分数推导，不引用作者测试或候选计算函数。实际源状态从公开API读取，并和原冻结真实Witness（`pilot-review/final/evidence/candidate-gate-da-forward.stdout`）精确比对。
