# H7 原D8接收者的四邻局部候选几何资格（HOLD）
固定原SurfaceDrainage明确完整D8斜边仅几何、两正交中间格必须已知，但其高度可以比端点高；不是实际游戏流体连通。MarinePotential的原positive shared cardinal face依赖其独立条件海洋/水头几何，不可借其海平面假设到这里。I2 original SurfaceContract.discretize 定义候选纯固体上边界firstAirAboveSolidY=ceil(H0)，highestSolid=firstFree−1（最小datum空固体没有highest，最大exclusive sentinel不是实际可用air位置）。本次只新增诊断测试门H7FacePathActualGate，不添加生产机制、实际地貌、D8改线、第二套全局四邻路由、真实水头/水量、跨域持久账或Minecraft fluid规则。

## 冻结最小方法
原H6双seed 32² p1，Gold(20848,-9616)、42(-9312,-6128)，真实完整 WorldKey reference、H0 Mapping epoch0,160/64/304、datum[-64,320)、sea63；仅每seed一次真实H6 FOUR_CHUNKS owner签发并原join，未重新跑两个布局或直接full基准；所有2048真实bed、prior、owner、route/receiver/rank/escape与原冻结H6两个layout共4096行逐字段精确匹配。H6实际打开同owner private source按绝对列查询，禁止 detached Result/伪造BedCandidate进入真实路径。
只对原D8 receiver为对角 S(sx,sz)→T(tx,tz) 的固定边，考察两个局部正交方案：S→Mx(tx,sz)→T，S→Mz(sx,tz)→T。没有自由选择接收者或全局连通求解。每个方案并行记录原连续H0与旧唯一WholeBlocks整数候选firstFree；分类STRICT_BOTH、NONINCREASING_WITH_FLAT、INTERMEDIATE_ABOVE_SOURCE、INTERMEDIATE_BELOW_RECEIVER、RECEIVER_ABOVE_SOURCE（仅受控反例）、UNKNOWN_BED、NO_REPRESENTABLE_SOLID、NO_FREE_BOUNDARY。连续可比较且max仍可能已知，但整数max-exclusive sentinel无实际可用自由格；min空柱不能当实心；缺测不作0。两腿非增只是一种必要几何观察，真实流体占据/竖向通行/碰撞、材质与真实水头均未知，**不是实际Minecraft四面通行证明**。同层/平阶不自动解决方向或真实水流。

## 实际发现
|seed|原对角|连续至少一方案strict|整数至少一方案strict|整数非增但无strict|仅整数非增、两连续方案均阻|
|---|---:|---:|---:|---:|---:|
|Gold|900|900|409|491|0|
|42|454|452|158|296|2|
1354原对角边、2708个实际中间格方案。Gold 1800连续strict；整数813 strict +987 flat。42 882连续strict +26 intermediate-above-source；整数293 strict +609 flat +6 intermediate-above-source。Gold全部900条两连续方案均非增；42为430/454两条均非增，16条一连续却两整数、6条一连续一整数、2条两连续阻而两整数非增。不是把圆整误差自动吸收入流；数学ceil可能掩盖实际连续几何坡障。

真实两个危险反例：
1. 42 (-9290,-6113)→(-9291,-6114)，源145.16276034442447、目标143.7386407852006；Mx145.66628947680707、Mz145.55640238295803 均高于源。两整数候选均146→146→144，第一腿平阶，不表示实际可流。
2. 42 (-9298,-6110)→(-9297,-6111)，源134.7189359190596、目标134.6579607865053；Mx134.88063191633975、Mz134.8737221233137 均高于源。四列firstFree=135，整数完全平阶，实际连续图仍双方上坡。
实际原四tile diagonal跨tile Gold59 /42 22，均来自同一真实owner，跨裁边仍只评价局部几何。原非对角receiver Gold0/42 445没有对角中间格问题，未篡改；原无receiver为Gold/42 each124外周OPEN_UNKNOWN与42一局部LOCAL_NO_DESCENT，方向/外部水文未建立，不把无receiver解释成干地、封闭湖或真实出口。原H0所有实际water UNKNOWN/head NA。
真实没有整数同时两路径均阻、缺测、空柱、max sentinel、mid低于目标或plateau receiver的自然正量案例；仅受控10算术示例覆盖：严格、连续上坡被掩盖、整数上坡、低于receiver、等高、strict变rounded-flat、反向、缺测、空solid及max sentinel。另7非法拒绝包括区域外坐标、不同epoch/列、伪DRY、datum外。受控不是生成自然地貌。

## 真实执行
固定 H6 unique runtime495，父SHA清单95c646ac70a0e9fffcb40182846a0adac5c718b2f8210a5306853de7f38b6660。实际 javac --release 21 -cp <H6-runtime> -d <new-classes> src/tw/experiment/H7FacePathActualGate.java exit0。原495逐字节+5 gate class，唯一500。四ea/da × 正反H6 owner发行和tile输入顺序：
java -ea/-da -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp <unique-runtime> tw.experiment.H7FacePathActualGate forward/reverse <exact frozen H6 TSV> <newdir>
各exit0、40342断言/7非法拒绝，三TSV/ stdout实际逐字节同一。40342包括冻结H6行hash/shape/identity与真几何比较，不宣称新增物理测试。旧105源43fixture456class及OB1–4锁verify-parent.py exit0。无旧全门/性能/Minecraft重复运行。
完整H6父源包与H7源根目录 REPLAY-H7.sh 能由固定pilot-root/payload/H3/H5/H4a/H6/H7源重建独立runtime再四模式cmp；bash-n 已过，未额外运行完整旧重建（已确切复用原495及实际编译新gate）。无网络/游戏、无生产和存档改动。

## 冻结归档边界
- src/tw/experiment/H7FacePathActualGate.java SHA a41c5b9ca8a34220477cd3aa358733e3507943442163ec9676fa2163a536ff0a
- runtime.sha256 500条 SHA26f2fbfe6bfa1429fe2e040cb8d8e57b6b88204efbbf35a8f6310a9d4c78d205
- REPLAY-H7.sh SHA f3820a1ebe8228291905de9fc0d8cad3c366fccf8a0ff8d5cbb1a1ce28e18f51
- final/ea-forward/paths.tsv 2708rows SHA8cdca23cc030b0ca9c216eabf2c5b44b01d201bad7638a703dd4cfa54ae930b4；edges.tsv1354rows SHA184e696402d65ab4b6159f60ba10d52ee5e68782b0605d6297c41d54bff4e7c9；controlled.tsv10rows SHAcaa97243b357a31c82b1d939fa0af5fedcde13019e5e2a94e0fe06b5e06b9717
- final/four-mode-sha256.tsv SHAcd8fac474d56fabd899565a2755f4fcefc6b42246c657881f4607bd2ecb6c479；四模式stdout SHA37914db0ab2a7531da96de2ddb7564592bdb2f8634e75ddb5585fc5cac465fd0；final内实际exit/err/out、compile/runtime锁/parent验证。
仅上述源、报告、runtime清单、复现入口、final的canonical输出及真实日志。排除classes/runtime/replay-modes（仅本地实际复验证据）。实际用处是提醒后续MC水文适配**不能直接把D8斜边或ceil非增当物理连通**；需要真实块面/竖向路径、液体占据与水一级权威。未获得这些，HOLD/NOT-INSTALL。作者停止写入。
