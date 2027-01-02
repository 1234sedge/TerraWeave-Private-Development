# TerraWeave A′｜手机 Dot 地理研究源码归档
**研究 HOLD / 非正式发布 / 无可安装 JAR。** 此目录直接提供可阅读研究源码和证据，不代表生产主线或真实气候/降水模型已经接入。四次阶段提交依次增加 OB1、OB2、OB3-R1、OB4 的历史，旧基线原件不变。
- 基线：`pilot-root/payload/source-lock.json` SHA256 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；105 Java、43 fixtures、456 class 字节预期。
- [OB1](STAGE-1.zh-CN.md)：单柱显式湿空气开域边界参考焓。
- [OB2](STAGE-2.zh-CN.md)：单柱显式暖相冷却与悬浮凝结。
- [OB3-R1](STAGE-3.zh-CN.md)：单次凝结液机械移出与条件接收库存/焓，严格处理微量数值误差。早期失败实现不可作为候选。
- [OB4](STAGE-4.zh-CN.md)：机械移出后暖相绝热参考焓再平衡，唯一共享 OB2 数值内核，独立 524 请求加压与合成内核复测。
- [归档与复现纪律](ARCHIVE-POLICY.zh-CN.md)；从仓库根目录执行 `bash mobile-geography-archive/REPLAY.sh 1`、`2`、`3`（当前阶段未含后续源码时仅能选已归档阶段）。
严格按源锁逐项核验，新 JDK 若不能达到精确 class oracle 则停止，不能修改锁或宣称原证据一致。跨平台不同环境结果为独立复测证据。

OB4 从仓库根目录使用专门脚本 `bash mobile-geography-archive/REPLAY-OB4.sh`（新建独立编译目录，候选 overlay 与原 OB3 重编，禁止旧 OB2/OB3 classpath 混入）。前三阶段仍由旧 REPLAY.sh 管理。

## 研发总路线（当前V2.0）
- [TerraWeave A′ 总研发路线图 V2.0](ROADMAP-V2.0.zh-CN.md)：负责人批准加速实际可玩、减少过度模拟、双研发线隔离并行，统一质量门禁；路线不是发布或正式协议改动。
- [STYLE-001 B1 风格基础架构与实际证据](../tw-style001/b1/START-HERE.zh-CN.md)：独立研究PASS，真实西欧预设未实现，HOLD。
