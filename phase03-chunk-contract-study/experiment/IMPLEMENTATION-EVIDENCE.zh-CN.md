# I2/Q6 区块接入前置：纯 Java 地理列读取 oracle（HOLD）
I1固定112源／487唯一class，源锁同6618dd4f，组合B2b/H3/E1。仅新增独立实际诊断门 I2ChunkBoundaryActualGate.java，没有新增生产接口、真正 Minecraft 区块写入、实际heightmap或新转换算法。

## 预登记完整实际窗口（只两种seed）
- GOLD 6542668978087074185，chunks (511,-705),(512,-705),(511,-704),(512,-704)，绝对X8176..8207/Z−11280..−11249。
- seed42，chunks (−1441,−673),(−1440,−673),(−1441,−672),(−1440,−672)，绝对X−23056..−23025/Z−10768..−10737。
- 每seed reference 与既有B2b隔离研究rule各4×256列，合计4096实际owner-columns；每seed有1024唯一绝对列。
- 固定 VerticalProfile test profile[-64,320)、sea参考63，原H0 Mapping(epoch0,160,64,304)。完整WorldKey/profile/producerVersion/epoch是身份，不承诺实际MC维度参数。

完全复用实际 AirReferenceScope.sample、TectonicContext原宏观、H0及SurfaceContract.discretize。每列输出精确chunk/local/abs坐标、完整身份、macro stage/version/mode/hex、H0 stage/status/hex、firstFreeSolidBoundary=原WholeBlocks firstAirAboveSolidY与highestSolidCandidate（空固体列NA），actualWater UNKNOWN、未知量NA、actualMaterial UNKNOWN、MCHeightmap UNVERIFIED、placement HOLD。
这些是连续候选床面及纯实心候选的离散几何边界，不是实际WORLD_SURFACE、OCEAN_FLOOR或MOTION_BLOCKING。没有实际水/材质/最终placement权威，不能将同名revision任意调用方WaterCandidate认作真实水：测试刻意证明旧数学discretize可接受伪造同revision DRY，但真正H0 water仍UNKNOWN且无head；I2仅从真实H0获取water，无公开任意receipt入口。实际Minecraft运行仍需独立读取固定Q5/Q6源码和真实区块状态。

## 实测
I1 487class原件逐字节保持；新增2个gate class，唯一runtime489，无重复classpath类。
每模式4096实际列，41,263断言、38非法输入/非法线程拒绝。整块批采样、每chunk独立冷启动/反序、同owner warm session正逆两轮、两线程独立scope并行全部逐位相同；跨owner/revision/epoch/profile/错误列拒绝，跨同一session线程拒绝。完整16×16边界采用长整数X/Z*16+15预检查；负坐标floorDiv/floorMod，截断整除不合法。边界正30M单点可读，但其所在完整chunk不在合法研究域；完整chunk index [-1,875,000,1,874,999]。没有强制相邻列相等，没有平滑接缝，没有实际区块接缝或并发生成认证。
B2b两固定窗：两seed各1024 H0和整格候选边界实际改变，Gold Δ≈−5（-0x1.400000000004p2..-0x1.3ffffffffffep2），seed42精确−5；原B2b冻结正锚旧新逐位吻合。均匀整体降高不代表坡度或美学改善。
真实负Y seed42(-9168,-6244) H0=-0x1.a1fe30c90bb62p5，首自由−52、最高固体−53；实际非负datum重采为UNREPRESENTABLE_DATUM，无bed数值、无量化结果。未从负海拔推实际水。旧SurfaceContractGate完整重跑10498 actual priors、93597断言、75拒绝，原两个profile每个整数±ULP、边界及未知等既定测试通过，与旧冻结stdout/两个TSV内容SHA完全匹配。

## 命令及证据
从I1完整源＋本I2源目录（或I1历史源码包展开并恢复同目录结构）：
1. Java21；python3 phase03-integration-study/experiment/compile-unique.py <new-I1-build>，重建I1并核对原runtime.sha256。实际本次直接复用已实编I1父runtime，检查487字节全等。
2. javac --release 21 -cp <I1-runtime> -d <new-I2-classes> phase03-chunk-contract-study/experiment/src/tw/experiment/I2ChunkBoundaryActualGate.java，exit0。
3. 两个class集合不相交，合并唯一 runtime，核新runtime.sha256。
4. java -ea/-da -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp <unique-runtime> tw.experiment.I2ChunkBoundaryActualGate forward/reverse <out.tsv>，四次exit0，两种seed固定而不扩种，四模式完全逐位一致。REPLAY-I2.sh 提供上述可复制命令（bash -n 已验，未整脚本重跑；实际本次分步命令已执行）。
5. java -ea -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp <unique-runtime> tw.surface.SurfaceContractGate pilot-root/payload/fixtures <new-output-dir>，exit0。旧stdout cmp exit0，2旧TSV SHA匹配。
6. python3 tw-style001/b1/experiment/verify-parent.py，exit0，原105 Java/43 fixtures/456class及OB1–4历史证据保持。

## 冻结交付清单
- src/tw/experiment/I2ChunkBoundaryActualGate.java SHA57b82ef499540d0e8f99c6f29e83e9ccfd130414fba6bbb195815fce34b3ed73。
- runtime.sha256 489行 SHA b2d0a98606274cdd4581a4a28c22b642812dbc886200a7367147b4cec8f0865b。
- REPLAY-I2.sh SHA df76763897beecf11bea216d80ff49718e0c1609e196e35dbddb6b87c1e58c1a。
- final/ea-forward.tsv，4096行+标题，四模式同一内容 SHA a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208。归档仅该TSV，另外3份本地实际生成留SHA和逐位对照，不重复归档。
- final/{ea,da}-{forward,reverse}.stdout 同 SHA3a016199ea7cb533bae421579015834948325196943370e99f2e27bb75cd353e、.stderr/.exit，compile.*、runtime-check.stdout、parent-verify.*。
- final/legacy-surface.stdout SHA146985da3d372a2192a39b372fab2ff9f6803fa2a246336e6e482bfa727a039e；legacy-surface.exit/.stderr、legacy-surface-cmp.exit。原大型TSV只记录SHA（actual macro 58a660d54b3ce3f8db0faf193e7c8e84926d1c45b29fbadc2dc13c358c6d62bb，controlled 305913403cdca5c5994eea51fb10b28bfdbb8f93b5e5742b9297c6a3d33056c9）；可重跑，无需重复存放。

已停止写入，原源、共享远端、存档均未修改。回滚：不采用I2独立gate/证据，不影响I1。独立审查及实际Minecraft gate尚需另行完成，作者不宣称正式可玩/可安装。
