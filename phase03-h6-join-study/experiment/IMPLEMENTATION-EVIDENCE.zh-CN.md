# H6 真实H0有限tile几何拼合（HOLD）
需求：分区采样后，原内部OPEN_UNKNOWN裁边不能作为真实外部出流/终止。冻结原核心和全部H3/H5/H4a源；已有SurfaceDrainage负责单一完整有限矩形的所有D8/rank/minimax，H3和H1各自为单一cut建立OPEN_UNKNOWN，H2并非几何拼合。MarinePotential原代码为单domain共享face，无跨域receipt导入；LandResidual/FaceTopology的材料几何/边界收支不混入本研究。故H6仅负责真实owner样本完整拼合，使用**一次原SurfaceDrainage.analyze(full beds, final perimeter)**，没有第二套水文、全局填洼、外部出流、真实水头、库存、地表润湿、持久事务/缓存或Minecraft生成代码。只有独立研究隔离两新Java文件。

## 最小契约
两个固定32×32 p1矩形：Gold seed6542668978087074185 origin(20848,-9616)，42 origin(-9312,-6128)，共2048不同真实空间列。每seed两预定布局：FOUR_CHUNKS 四16×16，TWO_STRIPS 两16×32，最终整域及绝对坐标完全相同。完整WorldKey reference、H0 Mapping epoch0,160,64,304, profile[-64,320),sea63。此32²研究接口不是生产通用tiling框架。
H6TileJoin.bind(mapping,expected,full,layout)私有Scope owner；必须完整revision和指定范围。Scope.issue(tileGrid)只发行layout中精确合法grid，从同一个mapping独立真实AirReferenceScope.sample(child columns)取得一次该tile真实H0，child保留真实Sample；不采整域后假切、不接受外部BedCandidate/Result/WaterCandidate或任意caller boundary。Tile owner构造器私有；即使数值、revision、world和tileGrid全部相同，其他Scope发行也拒绝。真实水始终UNKNOWN。
Scope.join固定输入完整性、owner/revision、coverage、每列身份、无重复无重叠，真实床引用不重建，不保留边界route/escape，构造128个最终真正外周OPEN_UNKNOWN无outsideBarrier，再调用唯一原SurfaceDrainage一次。没有物理sealed/outlet假设；未知床如发生仍由原核处理，不等于0（当前真实窗口无自然缺测）。完全确定的纯诊断重放，不等于跨期持久去重。
两布局各独立H6 owner，独立整域真实AirReferenceScope+H3.bind作为测试oracle，从另外真实样本对象生成全域结果；逐节点bed exact、route、receiver、plateauRank、hypothetical/declaredEscape及完整ordered boundaries相等，H6真实tile BedCandidate引用逐列保留。测试额外从Tile真实床局部调用原SurfaceDrainage，仅用于前后切边对照，不输入join结果。内部共享cardinal面只几何计数：四块64个共享面，每面旧2 directed cut face，旧256外周声明−128最终outer=128去除；条带32共享面，192−128=64。没有用材料FaceTopology作水量收支。

## 真正结果
|seed|布局|内部OPEN改类|原route/receiver变动列|escape变动列|跨tile receiver|cardinal/diag|跨两轴tile角|
|---|---|---:|---:|---:|---:|---|---:|
|Gold|4×16²|116|116|0|59|0/59|1|
|Gold|2×16×32|60|60|0|30|0/30|0|
|42|4×16²|116|116|120|27|5/22|0|
|42|2×16×32|60|60|120|9|3/6|0|

所有旧内部OPEN（116/60）变更为正确有限整域内部分类，最终外周仍OPEN_UNKNOWN，所有declaredEscape NA、水UNKNOWN/head NA。两个布局结果彼此完全相同，与独立整域完全相同。固定H5既有cross-corner Gold (20863,-9600)→(20864,-9601)，42cardinal(-9297,-6118)→(-9296,-6118)真实保持。D8对角只是计算图，不是Minecraft真实方块面流通。
独立compare-h5.py 实际核两布局各1250个旧H5 primary25重复坐标H0逐位相同、1058个严格已知旧内部route/receiver不变；E原25→新32无减小，实际重叠全相等（0 rise），只证明此有限扩展非自然流域闭合或更大范围稳定。
37个非法拒绝覆盖missing tile、duplicate同handle、同grid重新发行重叠、foreign layout、foreign同revision owner、过期epoch/foreign rule、wrong seed、错profile/revision、错误origin或pitch/shape、null、跨owner混合；原SurfaceDrainage受控duplicate/过期boundary拒绝（H6接口本身无caller boundary）。纯重放相同完整tile列表诊断相同，不能入账或宣持久防重。 
四ea/da × 正逆tile issuance/list与整域真实sample顺序，各2048个不同真实列×2join布局=4096实际输出row，26,366断言/37非法拒绝，实际逐字节等值。不含全历史性能或游戏运行。

## 编译、真实证据与重播
父 H4a 488唯一runtime SHA清单 c1599e8edb239ae41ba7fcc2b884efbe50a479b759dabff3383655b4ff05957d。实际javac --release 21 -cp <H4a-runtime> -d <new-classes> H6TileJoin.java 与H6TileJoinActualGate.java 各exit0，唯一合并runtime495（原488逐字节+7新class）。原105源43fixture456class及OB1–4锁verify-parent.py exit0。实际每mode：
java -ea/-da -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp <unique-runtime> tw.experiment.H6TileJoinActualGate forward/reverse <tsv>
皆exit0，stdout及tsv完全同。compare-h5.py exit0。
完整H4a父ZIP加H6源后，在根目录Java21运行REPLAY-H6.sh可仅从固定原pilot-root/payload、已归档H3/H5/H4a源码及本H6源重建并逐class检查，再四模式cmp（脚本bash-n已验，当前未额外重复旧全源码重编；本次真实已在精确父runtime新编两源运行）。
- H6TileJoin.java SHA1c231f4b7e74c7cacad4c073950ba01750d0c4b7218225570347b3c97db92db4
- H6TileJoinActualGate.java SHA14ebf833ece88e4179326b8abc390a4a94b291b5e2c21e98d6a5d58aca458f5e
- runtime.sha256 495行 SHA95c646ac70a0e9fffcb40182846a0adac5c718b2f8210a5306853de7f38b6660
- REPLAY-H6.sh SHAbf4256ea46d9032f3d08bddb5d30c7f8a9fad4ea1c3aa42e901d9f1dc0af5d0a
- compare-h5.py SHA1672cd13966b0784890f16444147cc49104083550803438c9f14a7dec7bb48c5
- final/ea-forward.tsv 4096 rows+header SHA1372d5115a48c9c0c6ed9a04775a7608f2a294d6d2d6d339999d14cffc3ec7c4。stdout SHA232cd2c0f1b0e379fcf0c6d301999000c7a04f8f30633f1444b09c0f50023106。
- final/four-mode-sha256.tsv SHA1d0980c7c4d129419d3a221fcf05e68a7cef90e2e259096356fa7f950fddb3de，所有模式真实日志/exit已保存final/replay-*，及compile/gate-compile/runtime-check/h5-compare/parent-verify。
只归档单canonical TSV，不含重复replay-modes/、classes/、runtime/或二进制。未改变旧生产、共享、远端、存档。只能证明有限H0几何拼合，无法认证实际外流、物理sealed/outlet、真实流域水头/水量、长期跨区域写入、一致性/并发生产与实际游戏。仍HOLD/NOT-INSTALL，作者停止写入。
