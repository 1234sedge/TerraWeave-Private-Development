# H5 有限水文地形出口／裁窗稳定性研究（HOLD）
仅复用实际旧H0→H3AssumedRunoff.bind→SurfaceDrainage.analyze 与 BasinStorage.observe。原核心已有D8严格下降/plateau rank、hypotheticalEscapeY有限cut minimax 与独立declared escape；旧盆容积门已有严格 <U四邻连通、八邻/等高合并、完整高环、开放边界及嵌套低点拒绝和精确条件容量。本任务不写第二套生产算法，不填洼、不设外部真出口、不推雨量、湖水、水头、实际汇流量或新地形。唯一新增Java测试门H5FiniteEscapeActualGate，test-only BFS仅在旧算法给出的E与其前一ULP寻找有限边缘可达证据，不重新生产minimax。全域实际水UNKNOWN、declaredEscape NA，真实湖泊和真实地下水未建立。没有Minecraft测试或生产源码、旧源、共享存档/远端更改。

## 实际双种子固定窗口
每seed一个真实p1 max25×25 AirReferenceScope，全部1250 distinct真实H0。全部较小裁窗共享最大域中**同一 BedCandidate 对象**，不复采不同数值；各裁窗仅声明真实 cardinal exterior 为 OPEN_UNKNOWN。
- Gold seed6542668978087074185，anchor(20864,-9600)，9×9 origin(20860,-9604)、17×17(20856,-9608)、25×25(20852,-9612)。
- seed42，实际H3 local sink(-9297,-6114)，9×9 origin(-9301,-6118)、17×17(-9305,-6122)、25×25(-9308,-6128)。旧H3独审11×11(-9302,-6119)额外仅重用同一既有25窗真实subset，无新增样地或采样；25旧H3另anchor(-9296,-6116)历史容量两值同样回读核对。
4模式各8692 checks、20非法输入拒绝；原H3 Gold9与42 25 的706 actual row bed/route/receiver/water状态独立compare-h3.py逐位完全吻合。原旧全部类别与同一sample的水字段不变。

## 真正发现的裁窗差异
|数据|9×9|17×17|25×25|
|---|---:|---:|---:|
|Gold anchor H0|141.02742738490113|同左|同左|
|Gold 有限D8 E|141.02742738490113|同左|同左|
|Gold 原D8 path节点数至各自crop boundary|5|9|13|
|42 sink H0|130.6054207019047|同左|同左|
|42 有限D8 E|132.041075502793|138.18961641352377|140.2533160845723|
|42 E处test D8有限边缘证据节点数|5|9|28|
|42 E处D4边缘可达|true|true|false|

42旧legacy11 E132.55177050483874，D4在E可达而nextDown(E)不可达，复现旧独审先验。25窗D4固定独立E4=140.71365490436403，其给定level与前一ULP经作者test-only flood复证；比D8高0.46033881979173。D8在所有6主窗和旧11都验证E有可达本cut边缘路径、nextDown(E)无；path最大床高等于E。E只表示有限采样集合、D8几何及OPEN_UNKNOWN假设得到的最乐观外缘门槛。**不能解释为自然湖水位或真实出水口**；D4不是MC真实液体传播认证。
42扩9→25同一anchor E增加8.212240581779298格、70/81重叠列E上升，17→25为120/289；9→17为58/81；旧11→25为86/121。所有成对嵌套重叠E不减。Gold相同交集E完全不变，但裁窗boundary改为inner后路线receiver实际改变32/64列。严格已知内部非平坦DOWNHILL/LOCAL_NO_DESCENT不变：每9窗49内列、17窗225内列；没有修正原床、没有人为平滑，也不宣称原D8在未采远处稳定。42 sink原D8严格局部流向仍LOCAL_NO_DESCENT；minimax path不是同一个“流路”。

## 原盆容积门真实结果
Gold E−ULP/E 在各窗anchor not below；E+ULP OPEN，均无容量。
42 crop9：E−ULP CONDITIONAL_COMPONENT_CAPACITY 6.707199547738241562910843640565872192382812500world³，E/E+ULP OPEN；在旧ceiling133.10839161263326时因为裁窗OPEN拒绝。
42 crop17/25：旧ceiling133.10839161263326同一16格连通组件精确条件容量20.433717076475431895232759416103363037109375000world³（作者用独立strict D4 at U 与 BigDecimal单位面积求和核原算法）；旧ceiling136.01862699915364 SECOND_SINK_OR_NESTED拒绝。旧H3不同观察anchor两结果同。
42 crop25 E−ULP SECOND_SINK_OR_NESTED，D4/D8 strict component120/120；E处 CORNER_OR_LEVEL_MERGE，D4/D8 strict120/120但<=E边缘67faces；E+ULP CORNER_OR_LEVEL_MERGE，D4仍120、D8跃至331。均拒发容量。因此不能把局部最低、E门槛或较小cut的6.707条件容量当水位/真实库存，不得把一个有限cut的稳定解释为整个自然流域完整。
受控反例：同真实床列表人为缺失一真实列的数值（UNKNOWN_BED非零、original observe UNAVAILABLE_BED），错误revision、遗漏/重复bed/边界、outside anchor、非法ceiling、p2原observe拒绝、伪设declared outlet仅作为受控错误观测，observe拒绝。没有试图给真实地形安假外部sill。实际H0并未出现自然缺测，控制例不是自然缺测证据。

## 文件与真实复现
从完整H3父ZIP（原源码和H3两个已有Java文件路径保持）根目录，Java21执行 bash phase03-h5-drainage-study/experiment/REPLAY-H5.sh。本次已真正运行exit0，原105源43fixture→456 class原oracle精确一致，已有H3两源+新增H5源重新编，唯一runtime472＝原H3 470原class逐字节+2新。旧核心与旧OB1–4锁 verify-parent.py exit0；无需现场预编class，不重复原全集测试、不运行Minecraft。
四真实mode ea/da × forward/reverse 同一H0/旧算法输入秩序变化，全部exit0，各8692断言20非法拒绝，三份TSV及stdout逐字节一致。clean-replay实际stdout SHA6e5a3abafaa45ee9887516676309251732410345ae0901eb620bcf4f4a2254ce，exit0。
- src/tw/experiment/H5FiniteEscapeActualGate.java SHA2f3b79fd7dd6f29edda0eadfe31d4d53c04259b0ba932170cca15933f199f8b5
- REPLAY-H5.sh SHA57fc90beb9d01522e1abcfb021bee9449eeee21ad4288997a4f35ba09e26de2d
- compare-h3.py SHA9be27ce877d329a11d67fcbfbcb1583187f0c3cc9dca7bae7dd131764331f40f
- runtime.sha256 472条 SHA bd7bc4a490e7b4ed2f7c0dcdc8c7f840d0e60211297242985a61f3e58ba6c647
- final/ea-forward/nodes.tsv 2111 rows SHA8bee07ef4750c1a0b6b712fa44c02b5bad085e4318a287f0668bf4ff0149d9dd；paths.tsv 75 rows SHA13229481bfe101a64993bd9195ae994218be99d332c887a866a58a1db460de12；basins.tsv 26 rows SHAbbaf4a67b1cd8905676ffdc295e9f258e031a37d9e870dc38abc51222cd7d2d6。
- final/four-mode-sha256.tsv SHAc12b7abd75edf80f3cfae5f5ef402df899eb6101dc79166cb923676c844cff2d；四mode实际 stdout/err/exit存final/replay-*，stdout同SHAd382329d258be8e2c072ff256ff3f2d92b8aa15bc93abcad3e0f82bf56a8d4f5；final/compile.*, clean-replay.*, parent-verify.*, h3-compare.*, runtime-lock.stdout。
归档只需上述文件与这份报告；不含replay-output/、classes/、重复TSV或编译产物。已有H3完整ZIP内保持原 source/fixtures/runtime清单和ea-forward.tsv，H5只增新目录。所有数值属于真实H0地形诊断，未获得水量/真实出口/实际边界物理证据。仍研究HOLD/NOT-INSTALL。作者停止写入。
