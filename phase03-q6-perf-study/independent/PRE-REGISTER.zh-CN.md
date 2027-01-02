# P0/Q6 独立复测预登记
只允许一轮真实性能，一个用户固定Gold种子 6542668978087074185，reference规则，I2 4个真实相邻16²块（511/512,−705/−704）1024列；不额外搜索较好结果或第二轮独立性能。作者唯一测量，独审不在其测量时另启动CPU负载。
- A现有TectonicContext.macroHeight单点（每次新Scratch）→MacroPrior→同原H0.generate→同WholeBlocks，B现有线程owner Session每真实chunk一次（受控创建关闭）逐列同计算，C现有samplePriors/macroHeightAll每chunk相同真实完整输出；不比较raw与H0、不同规则或不同工作量。每模式1024列一次计时；预热为预先固定短路径，不作为正式样本。交错按块A/B/C，保留执行顺序；若预算不足仅A/B，不伪造C结果。一轮不声称稳态/统计显著性；真实chunk为256列，C的整块计时不能除出伪P99单列。
- 完整四块rows逐位与既有I2真实独立oracle（Gold reference）核对，原H0、public macro mode/height、whole boundary、world/coord/status、水UNKNOWN不变。计时范围相同的测量输出与分配；不得把检查或输出I/O混于某一模式比较。若A/B分列计时，另保留chunk总wall和owner创建/close代价、C批计时；若仅CPU thread time差值，不称整个进程CPU。GC/分配采样不精确，ThreadAllocatedBytes只有真实可见enabled时才算真实线程累计。JFR原始文件与摘要/真实事件数量；JFR无事件不等于没有GC/分配/消耗。
- 明确P50/P95/P99算法（按实测粒度，nearest rank或linear必须一致）；吞吐量/相对倍数从实际总wall算；计时n1024列或n4 chunk，不作真实服务器MSPT、TPS/FPS、P99生成区块延时、实际内存RSS结论，不将一窗推广到火山区/世界规模/并发。
- 现有Scratch限额与全WorldKey owner，Session拒绝foreign thread且close丢弃全部临时缓存；禁止引入跨owner静态缓存、共享session或以seed代替规则/维度/identity。缓存只加速确定性权威输出，非世界状态。实际作者测量完成后才独审日志、计算、JFR及极少正确性，保留证据。真实MC接入/性能依旧独立HOLD。
最终冻结：A/B/C三路径均测量，32列/arm排除预热，四块顺序ABC/BCA/CAB/ACB，nearest rank。若已经起跑，不因追求更漂亮的输出、附加日志或样本而再运行。
