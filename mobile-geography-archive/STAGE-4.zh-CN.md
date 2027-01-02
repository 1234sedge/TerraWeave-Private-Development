# OB4 — 机械移出后暖相再平衡
[设计](../phase03-reequilibrium-study/design.md) · [作者实施证据](../phase03-reequilibrium-study/experiment/IMPLEMENTATION-EVIDENCE.zh-CN.md) · [独审](../phase03-reequilibrium-study/review/REVIEW.zh-CN.md) · [评分卡](../phase03-reequilibrium-study/delivery-docs/SCORECARD.json) · [接力](../phase03-reequilibrium-study/delivery-docs/NEXT_AGENT_PROMPT.zh-CN.md)

固定真实合法 OB3-R1 条件前态的低层干气、总水、参考焓、气压、接收槽，仅解暖域再平衡。候选以原 OB2 实现的独立 overlay 提取原求根共享核，并不将旧定义与新定义同时装入运行时。
- 作者实际四模式各 943 检查、30 接受、15 UNKNOWN、9 非法拒绝；独审 PASS 限本专项：四模式各1264检查，524请求精度扫描 4036检查、独立合成内核2025检查。旧OB2/OB3作者与独审共16实测回归，以及原OB3 1906请求扫，原stdout逐字节一致。
- [失败原测试](../phase03-reequilibrium-study/experiment/failed-fixture/WarmReequilibriumActualGate.java) 与真实失败日志未删。第一次近露点断言错误，经过独立计算证明该微量可表示，仅纠正期望并加强精确数值断言。
- [完整实际524请求原始扫](../phase03-reequilibrium-study/review/evidence/initial-sweep.stdout)、[精度审计JSON](../phase03-reequilibrium-study/review/evidence/sweep-oracle-expanded.json) 和[合成内核实际输出](../phase03-reequilibrium-study/review/evidence/synthetic-kernel.stdout) 直接可读。
- [便携复现脚本](REPLAY-OB4.sh)；[原证据逐文件 SHA 和归档状态](STAGE-4-EVIDENCE-DIGEST.tsv)。同内容旧回归日志和重复模式输出仅保留路径、原摘要及各退出码；原交付包不变。没有同一文件双写。所有局部回归都不是正式世界性能、真实天气、自然降水或 NeoForge FULL 证明。
**仍 HOLD / NOT INSTALL。没有新增实际空气动力、降雨、地表水权威或生产 owner。**
