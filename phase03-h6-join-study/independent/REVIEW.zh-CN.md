# H6 独立强复测：有限真实 H0 分块拼合
**裁决 PASS_FINITE_GEOMETRY_ONLY；实际水/无限流域/生产/游戏 HOLD。**

## 1. 固定来源和最小职责
- H6TileJoin.java SHA256 1c231f4b7e74c7cacad4c073950ba01750d0c4b7218225570347b3c97db92db4；H6TileJoinActualGate.java SHA256 14ebf833ece88e4179326b8abc390a4a94b291b5e2c21e98d6a5d58aca458f5e。
- 原冻结锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3，105源码、43 fixture、456原class逐项SHA完全一致。原H3 470类全部保留在H4a最终488父class；独编最终7候选类全部与作者逐位相同、无重名，唯一runtime495。源没有旧地理算法改写。
- SurfaceDrainage已经支持完整矩形、唯一像素/外周face校验、D8下降/平地rank和minimax；H5已独立实测裁窗条件逃逸阈值。H6仅将同一个私有Scope真实分开采集的tile H0床面重装到全域，保留实际bed对象，剔除内部裁窗人为未知边；只调用一次原SurfaceDrainage.analyze，不重造求解器，不合并局部route/escape。FaceTopology/EpochSettlement属于LandResidual真实物料交易/持久化语义，本研究没有物料结算，毋须重复其逻辑或宣称解决持久事务。
- 仅32×32、p1、16对齐、两种固定分割。bind要求Mapping/CandidateRevision一致；issue只接受规划矩形并自行AirReferenceScope.sample，私有Tile构造，不接受外部BedCandidate/Sample/Result/Boundary。join拒绝非自身Owner(即使相同revision)、重复/缺格/错布局/错误坐标，精确完整性预检；返回原生有限几何。可重复纯诊断，非全局幂等信用或线程事务；不接受外部出口或水头。Scope也可由其他合法Mapping构造，本门禁只验证两指定reference种子/版本；并未证明任意地图范围或跨版本。无假water从几何推导。
## 2. 实测复现
独立H6Original先独立全域AirReferenceScope.sample及直接原SurfaceDrainage，另独立每tile采样后原核局部分析，实际2048列/4096局部对照；每模式10250断言，真实采样prior、bed、water、status相等。四模式ea/da与正逆序输出完全一致。独立候选H6Independent四模式各20512断言、78拒绝、4096候选行；直接全域原核、正逆tile重新计算及两种分割精确相等，床面引用为真实对应tile对象。46k量级字段比对的精确数为每模式45056（4096×11），不是独立新样本数。拒绝含缺/重/异owner同revision/异seed/异epoch/错pitch或origin/跨布局/null/越界；重新issue同tile也不得替代另一tile；失败后同有效集合可重试纯几何。
独立Python Fraction对完整2048实际基准重新计算平方坡度最大下坡、rank和逐阈值BFS（非生产优先堆），12288字段完全一致。Gold 900 DOWNHILL+124外周，42 899 DOWNHILL+1 LOCAL_NO_DESCENT+124外周。两真实域均无平地rank正例、无真实缺床或空solid、无面积孔洞；已核对应可选rank/真实完整地形全等，不宣称新验证真实plateau或缺床正例。旧SurfaceDrainage原边界/缺床/plateau门之前已通过且未修改。H5两25×25实际1250旧床面逐位、1250跨裁窗逃逸阈值单调(本次25→32全部相等)、1058严格局部内部route/receiver/rank完全一致。
作者完整冻结原门：4模式在准确488父runtime独编后每次26366断言、37拒绝，4096行完全相同，与原作者exact TSV SHA 1372d5115a48c9c0c6ed9a04775a7608f2a294d6d2d6d339999d14cffc3ec7c4。另独立较小H3 470父runtime四模式亦逐位同，只验证没有H4a意外依赖，不是额外唯一场景。独立从实证TSV跨join/tile/group/坐标/boundary等23字段×4096=94208字段核验。真实macro prior/source模式/版本/epoch已Java独立逐项相等。所有最终exit0，无作者阻断。独立首个测试误将Sample对象equals作数值相等导致exit1，完整原测试与失败日志保留；Sample是private constructor对象，无equals；改为实际字段prior/bed/water/status逐一核对，此为独立测试修正，非作者失败、未放宽语义。
## 3. 真实裁窗对照
Gold seed6542668978087074185 域(20848,-9616)；42 域(-9312,-6128)，各1024列：
|seed|分割|唯一共享cardinal面|去内部局部OPEN节点|跨tile receiver（斜）|逃逸阈值变化|
|---|---|---:|---:|---:|---:|
|Gold|四16×16|64|116|59(59)|0|
|Gold|两16×32|32|60|30(30)|0|
|42|四16×16|64|116|27(22)|120|
|42|两16×32|32|60|9(6)|120|
四tile原局部256有向边减128，条带原192减64，两者均外128且仅OPEN_UNKNOWN。局部OPEN不是裁窗算法本身错误，而是将有限tile结果冒充完整域时的假终端。Gold(20863,-9600)→(20864,-9601)跨四tile角；42(-9297,-6118)→(-9296,-6118)真实共享边；方向/路径不是流量。D8斜连接不证明实际方块face水通行。42有120点假设逃逸阈值受内部裁窗改变，非实际水位或自然出口。两拆分同一有限域结果完全一致。H0与原独立全域不改，不人为堵缝/平滑/填洼。
## 4. 证据及未验
独立canonical original.tsv SHA909b01d0003c292cf94f6154fdb86fc9cf3acd2f99744f3ae814cd8eea0839b4；candidate.tsv SHA421e69f41ca7ec70f8b605b720cb8e3989bde1658eb54a6bea8bc6de75820a70；seams.tsv SHA5a136ffcd0201394b72971b511c4053d7daf0bfa429fa7d7ace38a4c278a7905；faces.tsv SHA012a7974f1a0daffce9c62ba37499a2d37f6a73d3d1841a4bcd07623af210551。作者复跑stdout SHA232cd2c0f1b0e379fcf0c6d301999000c7a04f8f30633f1444b09c0f50023106，独立候选stdout SHAce3f0db89c09c4096d007e89cabff26d290532a7546bf1c77ac8f59e353de071。复现 Java源码与Python oracle，实际原日志/exit均保留；清单仅保留一次canonical独立TSV、避免将重复模式输出与作者已存TSV再打包。需从同冻版重跑时可生成。
尚无真降水、库存、海陆/水头、外3D通行、无限流域完整性、实际跨区块水状态、全局调度持久缓存、吞吐、游戏FULL或正式发布。无性能测量复跑。无生产/远程写入。本次可复用的是有限同世界原H0采集拼合契约与原求解一次的取证方式；不能将32×32归并反复扩大取代真实生产跨域水文设计。下一步优先电脑真实游戏和合法外部水量证据，不继续重复几何。
