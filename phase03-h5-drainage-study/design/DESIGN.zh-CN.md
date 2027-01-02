# H5｜真实 H0 的裁窗出口与盆地阈值诊断

固定A′核心6618dd4fe242617b7a76853925d4ec779fb42d2c、已验H3 80e196cabffcd4d3798c15fdbe3d91f542e4344f、H4止损不新增供水、I2已验。PC Q7c2实际游戏接入独立；手机本项只读原源和实际H0，新增有限诊断门，不更改正式算法、床面、配置、远端或游戏，不创建自然水头/供水/库存。目标不是新湖泊算法，而是给以后真实跨区水道/盆地验收增加一条高价值实证：**裁窗未知边的 D8 minimax 不是自然溢流阈值，D8与实际相邻四-face通行不同；完整围合容量可在足够窗口内稳定，复杂嵌套时原规则拒绝发布。**

## 1 原源码调查和最小路线

- `core/tw/hydro/SurfaceDrainage.java`：Grid绝对有限格点、所有bed与外侧四向face明确一次；Node的route、receiver、hypotheticalEscapeY、declaredEscapeY是不同语义。Work.edge 仅已知实体床可通，D8对角需要两个正交中介有已知床，但**不要求其高度小于端点路径阈值**；所以完整床面上的D8可从角接触绕过两侧高墙，不保证实际Minecraft面连通。routes边界OPEN成立立即终止，此处 receiver 无值，不是假出口；plateau rank仅真实同高与已知本地下降，不从OPEN传递假下降。
- 原Work.escape(true)为已有优先队列 minimax 路由；从每个OPEN_UNKNOWN边界/缺邻的现有床高度以最乐观边界种子传播。`escape(false)`只含caller-declared外部路径条件；全实际OPEN_UNKNOWN且完整无未知洞时declaredEscape全空。边外真实连接尚无证据，不填closed/outlet或宣称外部已连接。实际 `Boundary` 也明确外部阈值为调用者假设，未来需证明不回流过该cut的真实外部路径。
- `core/tw/hydro/BasinStorage.java`：原 `observe` 只接受p1真实几何且全外界OPEN_UNKNOWN，严格低于U的D4 component；同时检查D8 component、<=U连接其他低单元、完整严格更高外环、OPEN_UNKNOWN暴露、唯一采样低点以及弱下降Reach。失败状态区分CORNER_OR_LEVEL_MERGE、OPEN_SURFACE_BOUNDARY、INCOMPLETE_HIGH_RING、SECOND_SINK_OR_NESTED等；成功的`CONDITIONAL_COMPONENT_CAPACITY`为该采样组件单位面积的精确几何容量 ∑(U−bed)，不能当湖库存、整体自然盆地或溢位。原`assume`/`solveAssumed`要求明确假定封界或单一sill、独立体积，不接收真实observe；本项不调用它们来制造真实水。
- 旧SurfaceDrainageGate已验证18690实际列/6窗、受控cut外部阈值复原、双向循环宣称outlet反例、未知床及D8斜边；BasinStorageGate已对42实际625列及2组容量/2组复杂拒绝实测。H3独立显式供给导致有限终端pending；H4真实降水未有权威。此前H3小窗只是单个固定观察，真正缺口是**相同实际坐标、同一个H0 owner、裁窗展开时的出口/容量边界现象与D4/D8差异**。已有算法已经足够回答，不造新spill solver、DEM fill或新增水流。

路线A（选）：一个只读真实H0 scope/seed，用原SurfaceDrainage在固定三个嵌套grid各自明示所有外界OPEN_UNKNOWN，直接复用同床对象；原BasinStorage针对固定ceilings诊断。测试oracle使用独立阈值flood，不写生产。路线B（拒）：把每块局部minimax直接封装成真实区域sill/debit或创建全域填洼/湖水规则；缺全域出口证据、D4实际连接、自然供水与边界库存；会制造跨界误差。此专项验证A即停止，优先可玩，不继续扩大H5窗口或研究复杂全局模拟。

原理参考：Barnes, Lehman, Mulla (2014) Priority-Flood, DOI https://doi.org/10.1016/j.cageo.2013.04.024 — DEM有限边缘条件下的填洼/分水几何，有别于实际水量。Barnes (2016), Parallel Priority-Flood Depression-Filling for Trillion Cell Digital Elevation Models on Desktops or Clusters, https://arxiv.org/abs/1606.06204 — tile之间需要全局spillover连接，而不是各自把未知cut当真实出口。仅作为算法思路和边界约束背景，不复制论文代码、不将论文当TW校准，不新增填洼机制。

## 2 固定范围和实际可证伪门

同旧reference WorldKey、profile -64..320 exclusive（连续顶面合法边界）、sea63、H0 mapping160/64/304 epoch0，真实床/水来自AirReferenceScope.sample（actualWater UNKNOWN，head空）。单seed只采一个外窗的完整625列；所有内部grid的BedCandidate引用同一个真实对象，不以重新采样或其他world改变边界。

|种子/anchor|9×9|17×17|25×25|
|---|---|---|---|
|GOLD6542668978087074185 (20864,-9600)，H3 HIGH|x0=20860,z0=-9604（原H3）|20856,-9608|20852,-9612|
|42 (-9297,-6114)，H3实际低点|-9301,-6118|-9305,-6122|-9308,-6128（原H3）|

两组共1250唯一H0列，分析三层共2*(81+289+625)=1990有限geometry行（重复观察不可叠加材料/水）。原grid均p1且内窗严格包含于外窗，无额外样点搜索。

- 同域内实际H0值、world/revision、coord、bed object完全一致。原旧床水状态不修改。所有实际外边界OPEN_UNKNOWN，declaredEscapeY空、若能到有限边界则hypotheticalEscapeY存在。对每对嵌套窗的所有重叠同列，完整床面、相同pitch、未知外缘时 E_small ≤ E_large。证明：到大窗未知外缘的任意合法路径必须先到小窗外缘，截取前缀不会提高最大床高，因此小窗最小最大床高不会大于大窗。此性质不适用于混入未知内洞、不同pitch/源或人为declared外条件。等值允许，有限外窗仍不认证真实全域出口。无法到边的情况不得强行补E。
- 独立 test-only threshold flood：同实际有限完整H0，对所有唯一床高排序，用独立flood判定 anchor 到该窗未知边的最早高度；D8对完整已知相邻合法，D4仅四向，E4≥E8。不得把此 oracle 加成第二个生产求解器。每个阈值保留真实值及路径到哪个本窗边，不声称物理水道；原directed downhill与minimax越坎路径不同，不混同。已知严格内点的原下坡唯一选择应重现；OPEN_BOUNDARY、未知邻点或plateau依赖窗边的receiver变化必须明确记录，不能跨cut拼接虚假出口。
- 原BasinStorage.observe每grid anchor用实际E8的nextDown/E8/nextUp；42额外固定旧test U133.10839161263326、136.01862699915364。阈值只是试验 ceiling（既非实际 head 也非有效真实 spill）。若严格D4组件已包含完整高环、无OPEN/其他sink且原观察门通过，精确单位面积容量必须与独立Σ(U−bed)一致；扩到足够域时可比较相同严格组件/容量，复杂嵌套、角合并与开放边界必须容量空。若U等于或低于anchor，合法拒绝。不能将E附近失败强行取“上一厘米正常”当真实湖容量。
- 负例：非p1、不同revision或grid外anchor、缺/重复/错位bed/face、实际UNKNOWN bed、调用者假定closed/outlet的观察被拒绝、将observe送solveAssumed被拒绝；有明确合理的原合成测试可引用，不再运行全部旧门。每个负例分开实证/未实测；不把仅形式核验写成全域已认证。

## 3 设计小实际原核见证（固定，不替作者和独审）

NativeCropWitness.java 通过真实原冻结AirReferenceScope/SurfaceDrainage/BasinStorage运行，独立sorted-height flood仅查两anchor的D4/D8，未添加生产算法；exit0，stderr空。

|真实anchor|9窗E8/E4|17窗E8/E4|25窗E8/E4|原D8有向路径终点|
|---|---:|---:|---:|---|
|Gold bed141.02742738490113|141.02742738490113/同|141.02742738490113/同|141.02742738490113/同|9/17/25分别4/8/12步到各自有限边 OPEN_BOUNDARY|
|42 bed130.6054207019047|132.041075502793/同|138.18961641352377/同|140.2533160845723/140.71365490436403|三窗均本地低点 LOCAL_NO_DESCENT，0 directed步|

42实际9至25的乐观未知外缘阈值增加8.2122405817793格；D4在25窗比D8高0.46033881979172975格（真实角跨差，非全局水位）。Gold三窗E与anchor同，不说明无真实下游阻碍，只说明有限域下坡路径已接到对应cut。不等于自然河流或瀑布。D8 directed path本地低点可停止，而minimax仍描述假想越高地至未知边缘的几何路径，二者不矛盾。

42观察`U=133.10839161263326`：9窗 OPEN_SURFACE_BOUNDARY，17/25均同样16格严格D4组件、完整ring min133.11194739703788、容量精确20.433717076475431895232759416103363037109375000 world³，25域还存在4个独立低格，未错误叠入。这个对照复用H3真实旧值，证明**局部几何有充分环证后，对进一步窗口扩张稳定，未据此宣称整个湖盆形状**。

42 9窗E下一ULP：旧核许可9格容量6.707199547738241562910843640565872192382812500 world³；E及下一ULP正向立即 OPEN_SURFACE_BOUNDARY，不能用这局部边当实际spill。17窗E前一ULP已 SECOND_SINK_OR_NESTED，weak87/88；25窗E前一ULP同拒，weak119/120。25窗E正/上一ULP CORNER_OR_LEVEL_MERGE，E处D4=120、D8严格=120但<=E连接210个其他低格；下一ULP D4仍120、D8=331，明确真实几何角/阈值连接。原规则**正确拒绝**这类复杂组件容量，不为了湖泊输出强行并盆。`U=136.01862699915364` 17/25均 SECOND_SINK_OR_NESTED，47严格D4中weak46。Gold E下/等 anchor不低，E下一ULP为OPEN_SURFACE_BOUNDARY，均无容量。所有head、实际水存量和物理spill均UNKNOWN。

## 4 Q7/Q6之后的实机用途与验收边界

正式真实水道接入要区别原始真实床、D8条件汇流、D4实际流体面通行、明确外部连接/真实水体与物料owner；不直接把未知cut的乐观路径界作为跨区流域出口或真实水声高程。每真实岩土/流道区域若使用局部证明，保存完整WorldKey/CandidateRevision/pitch/网格、已证相邻区域无回入循环的出口关系、独立边界库存和完整高环证据；复杂或边界竞争时保留UNKNOWN/未结算，不宣称接入完成。Q7实机水/材质算法仍须独立真实区块测试，避免通过视觉水面修饰隐藏错误。H3的模型假定供水不作为实机水位，E1材料假定不作为天然泥沙库存。当前观察已达到“早发现跨窗假出口风险”的目的，停止新增算法或扩大样本；不因一处盆地有条件容量就上正式生成。

## 5 复现、锁及停止

`TW009/toolchain/jdk21/bin/java --source 21 -cp pilot-root/clean/classes phase03-h5-drainage-study/design/NativeCropWitness.java` 使用已有Java21、无需新依赖，native.exit=0、stderr空。NativeCropWitness.java SHA256 d2f743ea9375b1ffcc2cb9ae92418c3d8f1db5e5964ca38c1241fc395c472bca，native.stdout SHA256 9ffb2a72d7449f1d24683b9f8f6cfaaf6b92b59644ac0850adfd87cc07e8c460。原SurfaceDrainage SHA256 4ba995513bce5046e561476dc4092f09e76cdc0edc50f3b282820dfd75a322b4，BasinStorage b488c5d485c303f3ade5ee44565f2639b578826727c1503b0d2fc2ace67e1afe。原静态/真实见证PASS；作者完整交集诊断与独审需另验，真实全域出口、自然spill、湖泊实际水量/水头、实机水道及跨区持久性均UNVERIFIED/HOLD。仅写本design，已停止，不改父源或生产/远端。
