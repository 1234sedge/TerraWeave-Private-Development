# P0 / Q6 性能前置：单轮真实Java核心读取（服务器性能HOLD）

固定 I2 5be865a153ef724e06a98d506b1e24d9dd133af9，原I1/core锁保持。一次JVM/JFR，一种子 GOLD 6542668978087074185；4个既有相邻完整16×16块，1024真实绝对列，各arm一次。32列/arm预热排除；真实ABC/BCA/CAB/ACB固定顺序。A原每列cold Scratch；B每chunk同线程原有owner Session；C原chunk batch；核心H0和WholeBlocks完全相同，无新缓存/算法。

|真实路径|总wall ms|线程CPU ms|累计线程分配 bytes|
|---|---:|---:|---:|
|A 每列cold|2937.871|2848.112|753056688|
|B 原Session|45.848|45.815|7410536|
|C 原批处理|34.163|34.230|7426088|

独立复核：1024×24=24576字段精确匹配，11276作者断言通过，三arm canonical读回复用同一SHA2c2a8c1c73d4f82f2fa8f4bbc60125a9457a9f73ed19c539a9c400fb844b4f0a。489 I2父class逐字节原样，新增6测量class。分配为累计线程分配，非RSS；同次有限纯Java基准的A/B总耗时比约64.08、A/C约86.00，分配约少99%，不能外推为实际游戏或全部地貌，与B/C差不具稳健排序证据。只4个chunk，不宣称稳健尾分位。A/B单列P50/P95/P99为2.157757/6.055490/13.145190ms与.002824/.060290/.337019ms；C无单列统计。JFR 12 spans、主线程1053采样，A 115 execution/908 allocation、B 1/12、C0/10；全记录8GC，精确40.549536ms（逐项截断原stdout 36ms仅原始信息）。真实A热点来自原地质重复查询和分配，不等于实际MC调用同样频率。

Q6建议：现成有界、同线程owner Session或每chunk原batch复用；不新建跨世界/跨线程长期全局cache，不在每个Y密度查询重复地理列计算，不在未核MC线程/phase时扩大所有权。先确认实际Q6调用频率与生命周期，再以真实Minecraft单轮性能及确定性门测量。真正FULL、吞吐/MSPT/TPS/峰值RSS、服务器发布依然HOLD。

## 复核入口
- design/PREREGISTER.zh-CN.md：预登记冻结；experiment/IMPLEMENTATION-EVIDENCE.zh-CN.md：实际结果；independent/REVIEW.zh-CN.md：独审；
- experiment/evidence/run/ 真实输入输出、逐列和逐块计时，以及筛选JFR热点；原JFR只保留本地SHA（可能包含运行环境），不随公开仓库/交付包分享。完整事件选择JSON不重复上传。
- 原I2完整源码包与本P0测试源可重建；GitHub compressed actual-readback.tsv.gz 可用 gzip -dk 恢复，其他保留精确文本。REPLAY-P0.sh是未来经授权单次新测的脚本；本轮不执行第二遍，时钟时间不要求逐位相等。此处只读原真实日志和JFR摘要做统计复核，不重复采样。
- 未修改生产源、main、正式存档或发布，不新增地理能力，停止写入。撤销P0即恢复I2。
