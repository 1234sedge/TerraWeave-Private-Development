# P0/Q6 地理列读取性能前置：单轮实测（HOLD）
仅纯 Java 地理读取候选；非 Minecraft FULL区块、服务器MSPT/TPS、并发探索或游戏性能。旧全部地理算法、缓存结构、生产源码和存档保持不变。

## 冻结方法
固定 I2 unique runtime489，SHA清单 b2d0a98606274cdd4581a4a28c22b642812dbc886200a7367147b4cec8f0865b。仅新增P0实际测试入口+6 class，唯一runtime495。仅GOLD seed6542668978087074185 reference rule，I2既有4个相邻完整chunk (511,-705),(512,-705),(511,-704),(512,-704)，1024真实绝对列，不扩种、不改配置。原H0 Mapping [-64,320), sea63, epoch0,160/64/304；每个arm相同的MacroPrior/H0.generate/WholeBlocks.discretize完整工作量。
- A 逐列 context.macroHeight(Point)：原实现每次新建Scratch。
- B 每chunk一个同线程owner Session：原实现一Scratch，包含Session开关耗时。
- C 原 SurfaceContract.samplePriors(profile,chunkColumns) 批量，然后完整H0/WholeBlocks；只测真实chunk端到端，不虚构单列百分位。
单JVM、各arm固定32同列预热，排除在测量。实测每arm各1024列一次，预登记chunk内arm顺序ABC/BCA/CAB/ACB，各arm n4 chunks。A/B每列真实wall，chunk wall含实际评估、A/B计时与结果收集，B含session open/close；C原批结果收集；相同工作量核心，但不将A/B真实列计时 overhead 当完全可比C细微差异。CPU/allocated由当前线程ThreadMXBean计数（累积alloc，不是RSS、heap峰值或实际GC回收），两者支持均实际true。近邻百分位nearest-rank；4 chunk下P95/P99为最大值，不作稳定分位推断。JFR设置profile、单记录，仅测量段，12个真实arm spans；真实事件采样不是精确时间/内存分配。Java21.0.13.1+2-LTS activeProcessorCount2, Xmx768m。一次执行5.508s，timeout240s守卫未触发，无第二次测量。

## 实际读回和测量
全部A/B/C逐项MacroPrior、水状态、bed/whole boundary及完整身份等值，原I2固定1024列逐字段核对。11276checks，实际读回3个arm canonical TSV字节一致 SHA2c2a8c1c73d4f82f2fa8f4bbc60125a9457a9f73ed19c539a9c400fb844b4f0a。所有真实水UNKNOWN；无材料、最终方块或MC heightmap权威追加。

|arm|四chunk总wall ms|线程CPU ms|累计线程分配 bytes|chunk P50 ms|chunk P95/P99 ms|
|---|---:|---:|---:|---:|---:|
|A|2937.871|2848.112|753056688|564.593|1278.612|
|B|45.848|45.815|7410536|8.832|18.572|
|C|34.163|34.230|7426088|3.221|15.168|

A真实每列P50/P95/P99：2.157757/6.055490/13.145190ms。B：0.002824/0.060290/0.337019ms。C不输出单列分位。固定窗口A分配约735407B/列，B7237、C7252B/列。
相对于A，该单轮B wall约64.08×，C约86.00×，总分配均减约99.0%。绝不能将这一数字外推为游戏TPS或宣称实际Q5存在同样开销；C/B细微比较也不稳定，C缺逐列计时开销，B/C成本尺度极小且存在JIT/GC/交错顺序影响。CPU计时调用略超wall计时区间，少数极短块CPU略大于wall是计时边界差异，非并行度；输出保留原始量。实际A first 1.279s其他0.503–0.592s，仍有明显预热/JIT影响，四个固定块不是广泛代表种子。不可推断cache命中精确数量，无额外性能轮。

## 真实热点和工程建议
JFR录制成功，403KiB原文件本地（不在GitHub公开）；12 spans，主线程1053实际样本，A 115 execution /908 allocation；B 1/12；C 0/10；outside-arm 1/6。全记录GC8次young G1，作者stdout逐事件取整合计36ms；独审从同一JFR精确按ns求和40.549536ms，以此为准。二者不是不同测量；未重新运行。A execution topFrame PlateGeometry.assignPlate39、pangaeaCore32、HashMap.getNode10；A allocation topFrame lobe178、FdLibm.Sin104/Cos103、ContinentalField.candidates101、Scratch.fine64。B/C采样太少，不比较具体热点或JFR分配百分比。
源码 TectonicContext java:L246 per-column fresh Scratch，L247–250 原批次 one Scratch，L260–279 owner-bound Session open/close；MacroGrid4有1024 node slot/16 tile memo，不必重复搭缓存。PlateGeometry原Scratch内的邻域与计划等有界复用；真实路径对同固定窗大幅减少重新计算/分配，数值记录全同。这是优先采用已有每chunk owner-bound Session/批API的工程证据，禁止新增共享全局缓存、禁止跨线程借Session，不修改核心物理。Q6真正适配入口若不能合并成chunk-owned生命周期，应先定位其实际调用频率、owner和顺序；实际Minecraft映射SDK目前手机未取得，无法认证Q6实际调用路径或性能改善。

## 唯一实测命令与证据
javac --release21 -cp <I2-runtime> -d <newclasses> src/tw/experiment/P0ActualCorePerf.java exit0（实际命令拼写--release 21）；I2 489 exact +6新，检查唯一runtime。一次：
timeout --signal=TERM 240s java -ea -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx768m -cp <unique-runtime> tw.experiment.P0ActualCorePerf <I2-canonical-tsv> <new-output-dir>
exit0。另用JDK jfr summary仅解析同一录制，不重测。parent verify-parent.py exit0。REPLAY-P0.sh仅提供经授权未来独立一次复现命令；本脚本bash -n已验，未运行完整脚本（禁止第二次性能轮）。
源 SHA8d7e8e90aef60c03d1830c91f82b038d1fd632604cf8d185d6dc6392af370cc4；runtime.sha256 495条 SHA0157ad482661ff80e40afc09489e63812263c6fac3ce61739c585a3826b0add7；REPLAY-P0.sh SHA7d962119fb25e73a4a31394ccfd874f7f9a776a9016ccc76eb0d0ec51d1a0873。
evidence/run.stdout d82c0032d05265fe4f5db73acdd3ae0cdb597a3dd9cbf13af1336fa2f485e448；actual-readback.tsv 2c2a8c1c73d4f82f2fa8f4bbc60125a9457a9f73ed19c539a9c400fb844b4f0a；chunk-timing.tsv 57b999ac8cab7b7b95e24598d16659d3b107d99ad7d72e421cf3ebe043dae069；column-timing.tsv 83f51de871aabf449ee1ccabcd44face0fcba372c41a8a9950eee6f5b77b60f1；jfr-hotspots.tsv 7db6e0f89e4cf677755a65e60ea8c6a0daae65ecfa8b81cd06eeeb704c458ad8；jfr-summary.txt 1e4a01110dac72ac1b1694756242e95b4ce174e66e2547e08887a8edeef7a772；原measurement.jfr仅本地，SHA1ec22dbb46c6390ae6227b159cfb09644a9c1bb1d8ca9c9ae00abbf638b5e5f2。归档不含原JFR（可能含运行环境/路径）、class或重复原产物。仅分享已筛选的小型事件计数/热点摘要与实际计时；本地保存原JFR SHA供授权审查。
保持HOLD。不修改生产源码/远程/共享存档，不宣告服务器性能通过。作者停止写入。
