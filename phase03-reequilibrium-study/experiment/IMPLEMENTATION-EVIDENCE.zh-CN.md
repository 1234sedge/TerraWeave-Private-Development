# TerraWeave A′ OB4 机械转移后暖相再平衡｜隔离实施证据
**状态：CONDITIONAL_WARM_REEQUILIBRIUM_EXPERIMENT / 研究 HOLD。非自然气象、降水、地表水文或游戏生成；生产未改。** 本轮仅研究从实际合法 OB3-R1 条件机械转移后得到的固定低层库存，求一次暖相参考焓平衡果断状态。无额外热、时间、风、水、动力/重力能或压力作功；地表人工接收槽原数值不改，原 H0 水仍 UNKNOWN。

## 1. 统一机制与实际来源
- 旧版 S2b3d.2a 锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；实际冻结 105 Java/43 fixture/456 precompiled class；原 OB1 8、OB2 13、OB3-R1 12 class、6 source/12 stdout SHA核对全部通过（frozen-parent 实际退出0）。没有重新编译旧完整地理工程。
- 唯一隔离目录新 `WarmCondensationExperiment.java` 是 OB2 **候选覆盖**，不改旧冻结 source/class/测试。只把原取值与 64 次二分的共同 equilibrium 核提为同类 package-private `equilibrium(profile,d,w,ps,t)`、`solveEquilibrium(profile,d,w,ps,oldT,target,upperTrial)`；旧 OB2 冷却入口、私态 owner、方向/压力/守恒门不变。保留原方程、饱和函数、全汽直接解、暖域/phase ambiguity、二分停止、比较及迭代次数原顺序。OB2、OB4 同一运行时只含这一份当前候选定义，旧 OB2 不在候选 classpath；OB3-R1 原源码重新编译，不复制/改变其算法。保留可读 `OB2-overlay.diff`（diff exit1表示存在差异；不是测试FAIL）。
- 新 Scope 持有自身 OB3 Scope，内部 `prepare(c,[OB1 request],Q,r)` 实际得到同一 H0 位置 canonical 1m/16步 86400s 与可选自己生成的合法 OB1，再收到同一 owner 的合法 OB2/OB3 accepted receipt 才签发不可伪造输入；外 Scope/非法值、输入缺失、上游拒绝不签发新状态；没有公开 State 注入，重复调用不积累或再入账。

## 2. 最小物理条件与数值边界
- 真实 OB3 已平衡的零转移或完全移出（UNSATURATED/SATURATED_LIQUID）检验原相容量、低层支持压力与 H 后逐位保留旧数值，ledger 转换量和残差精确0，iterations=0。
- NEEDS_REEQUILIBRATION：`D=d, W=v0+l0, H*=H0, ps,p_mid` 唯一固定；悬浮液等量支持空气柱质量。低层室温暖域严格在273.15<T≤308.15K，surface p 50–110kPa。初始冻结温度下 v0 明确低于暖容量；旧 W 若不能表示正剩余 L 一律拒绝。调用已共享的 OB2 equilibrium：`v=min(W,WarmSaturationCapacity(T,ps,D))`、`l=W-v`，`H=(D*cpd+v*cpv+l*cpl)*(T−Tref)+v*Lv`。无需额外 latent 源，凝结热已经存入参考焓。
- 上界 equilibrium(T0) 必须参考焓大于旧真实 H，低界273.15K 若无法找到严格暖相根拒绝。全汽试解若明确低于容量则返回 UNSATURATED（l精确0）；否则有界求根并验证实际汽相在容量数值边界、总水明确超过容量才 SATURATED_LIQUID。未判定的相界和冷域不当作有效相。
- 正转换方向必须 v'>v0、l'<l0、T'<T0；不能以 bitwise 未变冒充已结算。全柱守恒之外，逐笔 evaporation 信号门：`Δv=v'−v0, Δl=l0−l'` 要求二者分别正常正浮点；分别比较液扣与汽入、显热减少与隐热增加、代表态 Lv*v 差、完整 H residual；均在1%相对误差加 ULP保守余量内。显热通过稳定代数 `C0*(T0−T')−(Δv*cpv−Δl*cpl)*(T'−Tref)`，核储量误差而不重复施加潜热。此1%是计算精度合格边界，非实际云物理精度。守恒残差仍同时执行原绝对量级门。上层/接收槽 s/Tskin/Hskin 和 ps/pm bitwise 不动；压力只从固定支持库存审计，不另初始化或扣除悬浮液。失败无 state/ledger，不会输出“已平衡”的误导值。

## 3. 实际命令与证据
工作目录为仓库根；本机已装 Temurin21.0.13.1。以下是最终候选实际命令和父锁，均退出0；四模式命令分别以 -ea/-da 和 forward/reverse 中的组合执行。 
```sh
D=phase03-reequilibrium-study/experiment
J=TW009/toolchain/jdk21/bin
CP=phase03-open-study/experiment/classes:pilot-root/clean/classes
mkdir "$D/final-classes"
"$J/javac" --release 21 -cp "$CP" -d "$D/final-classes" \
 "$D/src/tw/experiment/WarmCondensationExperiment.java" \
 phase03-condensation-study/experiment/src/tw/experiment/WarmCondensationActualGate.java \
 phase03-deposition-study/experiment/src/tw/experiment/CondensateDepositionExperiment.java \
 phase03-deposition-study/experiment/src/tw/experiment/CondensateDepositionActualGate.java \
 "$D/src/tw/experiment/WarmReequilibriumExperiment.java" "$D/src/tw/experiment/WarmReequilibriumActualGate.java"
CP="$D/final-classes:$CP"
for mode in ea da; do for direction in forward reverse; do
 "$J/java" "-$mode" -cp "$CP" tw.experiment.WarmReequilibriumActualGate "$direction"
 "$J/java" "-$mode" -cp "$CP" tw.experiment.WarmCondensationActualGate "$direction"
 "$J/java" "-$mode" -cp "$CP" tw.experiment.CondensateDepositionActualGate "$direction"
done; done
python "$D/fixture-expected.py" phase03-deposition-study/experiment/forward.stdout
python "$D/realized-phase-audit.py" "$D/ea-forward.stdout"
python "$D/verify-frozen-parent.py"
```

最终 compile.exit=0；38新编译 definitions（包含两份旧测试 gate及重编候选 OB3），class manifest SHA `89bbcbda21157a8b22c9005abfbe2aa6747ae0b2f259ed2cfa6747581079c347`。四个 OB4 实际模式各 **943检查，30接受，15 UNKNOWN，9非法拒绝**，每模式stdout完整 SHA `3e9bb6d3cbf712135f135d989c238cb29bffe60d08869062d70dcbbdfdacd6da`，4次完全相同。实际两 H0 位置、canonical 与湿空气OB1输入两类，共18正转换、12无变化解；含旧态反复16次四线程同输入核对，同一 token 不累计。独立审查仍另有 Agent。旧 OB2/OB3 共8模式实际退出0，每模式与原冻结 stdout byte-identical (OB2 682 checks，OB3-R1 1497 checks)。锁定源码 SHA256：
- WarmCondensationExperiment overlay `138c76d977cfa36badced4e63ea3ac81127b95efd71c222aee4d363d876a6dfb`；
- WarmReequilibriumExperiment `2abb36c0cff2cadc988c00d42f314ffc9f7925c42634f1b5a61fadbacf96bf70`；
- WarmReequilibriumActualGate `628d13114d66224082b7a61d56208690df95757b230cd6226d4033a0c31d442c`。

| 实际位置/输入 | OB3冻结 Ta K | OB4 Ta K | 蒸发回气相 kg/m² | 结态 |
|---|---:|---:|---:|---|
| 高 canonical Q10e6 r=.25 |274.04811737566|274.04792670834|3.7355889858e−5|SATURATED_LIQUID|
| 低 canonical 同条件|275.29629154236|275.29609750520|3.9088421294e−5|SATURATED_LIQUID|
| 高 OB1 同条件|276.45117404331|276.45096475605|4.2857289826e−5|SATURATED_LIQUID|
| 低 OB1 同条件|277.51230728031|277.51209631702|4.4353497614e−5|SATURATED_LIQUID|
| 两点两输入，r=L−1e−6 |各前态|均严格下降|约1e−6，残液精确0|UNSATURATED|
| 两点两输入，r=nextDown(L)|各前态|无输出|不可表示的正液余|UNKNOWN_MODEL_LIMIT|
| canonical 两点前已近冰点 Qmax−1（实际 hex），r=.1|>273.15|无输出|无严格暖相根|UNKNOWN_MODEL_LIMIT|

### 真实首次失败与保留
原作者自测误以为 near-dew-half 只能因微量拒绝，实际高点通过导致第一次 gate exit1（原 gate 源和真实失败 stdout/stderr/exit 已放 failed-fixture）。没有改候选来满足预期。测试前根据冻结真实 OB3 数值独立 Decimal90 计算得到仍有可分辨平衡根：高/低蒸发量1.7315744056092607e−11 / 2.2113271893512505e−11 kg/m²（潜热约4.33e−5 /5.53e−5 J/m²），实际 Java 1.7320367362572142e−11 /2.211741900737252e−11。真实条件相对误差约0.0267% /0.0188%，实际逐笔守恒相对均远低于1%。因此改正为两个明确饱和有液正例，并**新增**独立预计算相对量断言1%，没有放宽候选数值门。仍保持 nextDown(L) 无法代表正蒸发、近冰点无根、上游拒绝等负例。
- `fixture-expected.py` 从冻结旧 OB3 本地对照输出独立 Decimal90 解（300步 test-only，以原模型公式推导，不引用候选数值核）；正例上表 T/v/l 与冻结期望逐个核对（1e−10）。
- `realized-phase-audit.py` 对最终18个实际正转换，用精确 Decimal90 二进制端点重新计算实际蒸发/显热/潜热/储H；5类相对误差最大依次 1.28199e−5（汽液）、4.79669e−4（显/潜热）、4.73179e−4（储H）、5.00140e−4（重建H相对旧存储）、4.79669e−4（重建前后 H），均 ≤.01。审计退出0，原始逐笔输出保存。此为作者有限样本，不是全面的数值包络，独审另有Agent。

## 4. 风险、权限和回滚
仅一个黄金种子两个实际 H0 柱，不是多种子自然云空气场。循环求根暖区外/精度极微/相界 HOLD；无相动力学、冰相、落雨速率、外界气团供给、压力功和自然水文；悬浮液仍全部支持柱质量，地表接收槽仍人工有限条件。无正式 NeoForge FULL、性能、视觉或实际天气，工程总分不得从本试验增加。旧基线未更改，回滚仅不选择新隔离 overlay/runtime。停止写入，等待独立审查与批准。不得将两份不同 OB2 定义同时接入同一候选，也不得把本隔离算法作为第二实际气象owner。
