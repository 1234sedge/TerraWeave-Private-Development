# TerraWeave A′ Phase03 OB3｜有限悬浮液机械转移／参考焓收支实施回执（R1）
**状态：CONDITIONAL_CONDENSATE_TRANSFER_EXPERIMENT，研究HOLD。** 本专项仅解决已经形成的悬浮暖液在一次明确给定机械移出量下，空气与人工canonical试验储水箱的液质量、参考焓及支撑压力账；不建立自然降水率、气候时步、真实云雨、真实地表水owner、存档或生成机制。任意正转移有余液即明确暂态NEEDS_REEQUILIBRATION；未模拟后续相态弛豫。

## 1. 实际源与修改范围
- 仅 phase03-deposition-study/experiment 新增隔离Java原型和作者门，另存失败候选和证据；未改已有源码、主线、正式协议、存档或远程分支。
- 现实冻结父S2b3d.2a锁 SHA256 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。本轮前后实际重哈希105份Java、43份夹具、456旧预编译class、OB1原型8class、OB2原型及门共13class、二者4源及8历史stdout主记录均匹配；baseline-before/after.stdout字节一致、exit0（可独立重跑 verify-frozen-parent.py）。没有重新构建旧工程，没有冒充旧47+28地理门新实测。
- OB3独有Scope内部调用WarmCondensationExperiment.Scope.prepare/cool，取实际真实1m canonical（86400s/16步）或自有合法OB1再经OB2接受收据，不接受调用者伪造的公开State/Result。Token仅供本Scope，身份由H0对象、revision、固定profile及canonical原收据核对；OB1/OB2未知/拒绝不能默认为零供下一阶段。无新地理owner。
- 12个实际锚位于同一黄金种子6542668978087074185的高(20864,-9600)、低(21888,-9600)两实际H0位置。四个Q10e6 canonical/OB1锚；Q8e6/Q4e6 canonical各两；R1新增near-ice/near-dew canonical各两。所有冷却和转移量都是明确人工试验，不是实际天气或日平均自然强迫。

## 2. 数据契约与物理限制
输入r为显式kg/m²悬浮液机械移出量，Optional空=UNKNOWN_INPUT，负值、非有限、foreign token、null拒绝。正r仅在OB2 SATURATED_LIQUID且0<r≤l，严格不得超支；全量r=l余液exact0；重复对同一token执行是替代反事实而非可累积借/贷，OB3 Result无入口能作为新的Input。
- 冻结D、已有v、低层T与上层质量，l'=l−r。Etransfer=r*cp_liquid*(Tair−273.15)（参考显焓）。相变潜焓在OB2库存早已结算，不增加第二个Lv项。airHa' = [D cpd+v cpv+l' cpl]*(Tair−273.15)+Lv*v，独立核对与旧Ha−E的一致性。
- 接收方来自原canonical实际试验tank水质量/有效皮肤温度/参考焓，S'=S+r，Hg'=Hg+E，Tskin'=273.15+Hg'/(原Profile Csub+S' cpl)，核对混合凸区间与实际重构参考焓。高点原条件dry可在试验箱中接收显式液体，不能据此改H0 UNKNOWN或签发WaterCandidate、自然湖或地表湿布。输出没有真实head/降水/地下水。
- p_s/p_mid由旧上层质量、低层D+v+l'支撑质量重新计算（p_top、g取自冻结Profile），不重新锚定几何压强，不补空气质量抵消水重。一次移出只算一次；无势能/动能/压力功，不是完整流体总能量。
- 正转移的终态调用**唯一既有WarmSaturationCapacity**，固定原T和v、改变p_s，必须明确低于容量。l'>0 -> NEEDS_REEQUILIBRATION（人工机械瞬态为非平衡），l'=0 -> UNSATURATED。AT/ABOVE、暖液/压强模型超域，或任何未能表示的变化拒绝，无终态数值。零转移逐位保留原OB2/原人工tank值及相态。初始、后续H0原水仍UNKNOWN，canonical皮肤/上层/时间/原收据不变。

## 3. 独审真实P2缺陷及唯一返修
初始实验原型255eee1ff9cf16a41e0489dc3fb6ba962b7c5b38e477823e23ca8270e43dda82通过作者既有4模式（每模式1157检查、30接受、24UNKNOWN、11非法拒绝），原样保留 failed-tiny-v1/src、classes、classes.sha256、4模式及编译日志。stdout旧SHA34a9abf5bdb7835599d6e94ef76c64af382b82995fc20f4f557039191d225c5c。独立Reviewer发现：极小正量即使旧版实际增减非零，绝对库存残差仍很小，但单腿相对误差可严重失真，不能据此签发精确机械移出量。旧版高点near-ice r=0x1.de7c98a1bed94p-21，存储地表焓实际贷记相对误差79.0%、重构焓795.1%、空气焓11.9%；低点near-ice r=0x1.0bccb0ed19a1fp-19，存储地表焓82.17%、重构焓1848.34%。普通Q10亦有重构焓20–25%误差。原独审扫查及独立Decimal80见证一并保留 failed-tiny-v1/independent-tiny.run.stdout 和 tiny-decimal-witness.json（参照review/实际原始证据）。
- R1仅补数学通用的逐腿“正信号数值分辨资格”：空/零、不真实借贷、物理状态边界和旧绝对守恒全部保留。7条实际实现量：空气液借记、接收液贷记、空气存储参考焓借记、接收存储参考焓贷记、由实际表示的新S/Tskin重构的接收焓贷记、p_s和p_mid降幅，分别与r/E/g*r/g*r/2比较。**每腿至多1%相对数值误差**（不是物理预测精度）；比较时另外计8 ULP(requested/actual delta)余量，接收重构焓增加4*(ulp(重构Hg)+ulp(原Hg))两端保守舍入余量（正量乘加热容量及最后乘法；临近T与273.15减法精确）。任何不满足则UNKNOWN，无返回状态，净量闭合不得遮掩单腿。
- 旧版本真负例证明：将R1强化作者门独立编译到 failed-tiny-v1/regression-gate-only，class path选旧255eee实现；compile exit0，run exit1，精确首个错误 independent-Q10-tiny-relative-error（实际旧错误接受），日志完整保留。R1同6个准确十六进制Q/r坏见证全部UNKNOWN；原正例不删除，另增near-ice明确可分辨正量（2048*ulp(Hg)/液态比焓）及near-dew半量，实际接受。
- 不是扩大范围或逐点补丁；同一逐腿规则作用于所有正转移，旧干湿锚/大小量分布均适用。若再有重大问题，停止此路线而非无限补丁。

## 4. R1 实际命令和证据
工作目录 <repository-root>。仅编译增量Java，Java21.0.13.1，未安装依赖。
```sh
D=phase03-deposition-study/experiment
J=TW009/toolchain/jdk21/bin
CP=phase03-condensation-study/experiment/classes:phase03-open-study/experiment/classes:pilot-root/clean/classes
python "$D/verify-frozen-parent.py"
"$J/javac" --release 21 -cp "$CP" -d "$D/classes" "$D/src/tw/experiment/CondensateDepositionExperiment.java" "$D/src/tw/experiment/CondensateDepositionActualGate.java"
"$J/java" -ea -cp "$D/classes:$CP" tw.experiment.CondensateDepositionActualGate forward
"$J/java" -ea -cp "$D/classes:$CP" tw.experiment.CondensateDepositionActualGate reverse
"$J/java" -da -cp "$D/classes:$CP" tw.experiment.CondensateDepositionActualGate forward
"$J/java" -da -cp "$D/classes:$CP" tw.experiment.CondensateDepositionActualGate reverse
python "$D/fixture-expected.py" pilot-stage/quick-forward.stdout phase03-condensation-study/experiment/forward.stdout
python "$D/realized-leg-audit.py" "$D/forward.stdout"
```
R1编译和四模式均实际exit0；每模式1497检查、34接受、30UNKNOWN、11非法拒绝，12真实锚/2真实H0点。含4锚各16次四线程准确纯重放，非累积存量。四模式STDOUT SHA256完全一致4d463f7e5d9334438b3cb75aa3d8ff4c83af73d215e38a01a0b2c37a679294cb，stderr空。4锚Q10原正常/近全/小量/全量正例仍通过；精确旧近冰/露点/普通坏见证共6个拒绝；近冰点可分辨入口仍通过。作者验证不代独审。
- 新原型SHA256 67a36b332c0d65481c83226cd5083800618395cef0afdc1ac65aaa46ba76b26b
- 新作者门SHA256 dfd81e10871d80105bb3202e1aca7c14c2eaae08ad2310b4cd466c2664f78904
- 12个新class含作者门清单 classes.sha256 SHA256 2508def86342c009ab06483e3dfbb5b62877b0d87e0c3c5498cd6df45a4f654e。
- R1 34接受案例最大账面绝对余额：干气与汽库存0、空气液量8.22666e−17kg/m²、接收端5.35127e−14kg/m²、联合水量5.35127e−14kg/m²；空气参考焓1.91540e−9J/m²、接收端7.35417e−9J/m²、联合7.45058e−9J/m²；p_s及mid压力1.10791e−11/9.26659e−12Pa。
- 作者实际输出独立Decimal80算术重构（realized-leg-audit.py，exit0）对上述28个正量验算7腿，最大相对误差依次为8.2267e−11、2.1963e−7、5.0904e−7、1.1911e−6、**0.00439888863387=0.43989%**、6.7208e−6、6.7208e−6，全≤1%；未用双端净余额替代单腿。
- 先于候选门固定的Decimal80预期，fixture-expected.py从既有冻结pilot实际原结果及OB2实际结果读取十六进制binary64；canonical tank参考焓取原FINAL字段10，不是低层空气焓字段11；中点压力使用g/2。脚本exit0不依赖OB3代码/输出，印证以下条件计算，非独审Agent报告。

### Q10e6试验冷却后 r=.25 kg/m² 机械转移
| 实际锚 | 条件空气余液kg/m² | E转移J/m² | 新p_surface Pa | 人工tank水kg/m² | 新皮肤K |
|---|---:|---:|---:|---:|---:|
| 高canonical | .293530990670 | 938.532657568 | 83319.466398 | .25 | 296.882100110 |
| 低canonical | .994596205591 | 2242.87466177 | 85028.9477616 | 999.386 | 290.653331780 |
| 高合法OB1 | .421905598141 | 3449.72687526 | 83515.599398 | .25 | 296.883355052 |
| 低合法OB1 | 1.08546323587 | 4558.61110793 | 85225.0807616 | 999.386 | 290.653706651 |

均为NEEDS_REEQUILIBRATION，不再是饱和相平衡。全量移出余液exact0、明确低于容量；以canonical高/低全量为例，r=.543530990670/1.24459620559（kg/m²），p_s=83316.5878423/85019.1941047Pa，受体液质量依实际边界账结算。空气T/v未变，人工接收区冷液显焓随质量混合，不建立真实新水头或自然降水。

## 5. 结论边界和停写
仅隔离暖相机械传输及人工储水箱参考显焓; 部分传输后不平衡状态必须由将来明确批准的物理过程处理。未模拟自然凝结沉降率、动力、蒸发弛豫、冰相、跨地域水文、真实降水或世界变化。不输出可安装JAR，也不冒充Minecraft实机/FULL/性能/全域地貌评分提升；已有工程健康与世界生成视觉/真实性评分不凭此上调。正式接入前需明确真实地表的单一数据权威以及跨区域/时间过程，不允许把此试验箱新建为第二生产owner。原工程回滚方法仅为不采用此隔离目录，无既有文件需回滚。旧版失败证据保留供后续反例，R1作为唯一返修候选，继续等待独立审查。作者提交本回执后停写。
