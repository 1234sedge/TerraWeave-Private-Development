# B4｜最终地理床面Hn上游来源资格（HOLD_NO_HN_AUTHORITY）
固定原地理父6618dd4fe242617b7a76853925d4ec779fb42d2c，原锁b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；B3固定0139f3b6c8e2baed1bf75819618cd6edf0e3e34d，E1 750e63a437def7b5edbfb92daacb43a204cf6e1c，M1 c5c424cb4059cdf6f802655df24630355b0cb726。电脑Q9a实际床面观测独立进行；本次只新增Hn来源资格研究，不改生产地理核心、旧存档或游戏。
- 审查冻结105 Java（36 core/11 research/58 verification）。目前原InitialSurfaceH0.generate真实私有Sample/BedCandidate提供实际初始几何，真实水及材料未知。现有SurfaceContract.discretize核数值和坐标身份，不负责实际source owner；公开BedCandidate和合法Revision可由调用者构造。LandResidual.Stock.KNOWN和Cell开口可接受调用值，EpochSettlement/Checkpoint验证内部守恒与持久状态，不自动赋予自然土层、岩性或最终床来源。
- B3两固定真实2×2 p1微域Gold(20480,9216)、42(-9264,-6176)共8真实H0，与原B3逐位相同。作者四模式各118检查/10拒绝、三个canonical表完全一致；原105源码/43fixture/456class逐项锁，最小原456+3新诊断class=459。输出HnProduced=0指本次未产生任何Hn，不是数值为0。actual water/material均UNKNOWN，Hn NA/HOLD。
- 两个受控数值反例：真实Gold候选firstFree68，合法同revision调用伪床+1或重命名为Hn均可被数值转换得69；42真实50→伪51。原转换器不是认证接口，不能由caller候选取代原权威。测试跨revision/坐标拒绝，不修改原转换器合同。
- 受控闭域caller KNOWN算术可VALIDATED_CLOSED，而MODEL_ASSUMED→PROVISIONAL_NO_PUBLISH、UNKNOWN→UNKNOWN_NO_PUBLISH；独立同一原H0的2×2控制有非零移动且总4 world³严格守恒，在故意把人造1格活动层标签为KNOWN时仍能VALIDATED_CLOSED，证明算术闭合并不代表天然物料或Hn已验证。独审8真H0/14控制 ea/da各70检查/40拒、作者四模式独立复跑同原三个表，外加B3来源篡改加LF实际拒绝，无输出。控制证据不是生产状态。
- 最小缺失producer：可信实际岩性/活动层初始库存（明确几何体积、有效面积、物料类型、单位及坐标/revision）、真实侵蚀/沉积驱动和边界、多阶段守恒及一致发布、最终床唯一所有者与下游匹配。现阶段实际证据仅支持H0初始几何适配；保留原版材料洞矿等的待验游戏路线，不能把初始H0改名为Hn、不能把已验E1假设库存作为天然地质。
- 从B3最小完整父源码ZIP提取，追加SOURCES.sha256明确的E1原源/原始作者表与M1原表精确字节；完整Java21源重播（REPLAY-B4.sh）真实exit0，原105/43/456保持，459唯一runtime，四模式三个表逐字节相同。云电脑一次掉线中断实际测试，重连后已实测；不把首次未运行标通过。
入口：design/DESIGN-AND-AUTHORITY.zh-CN.md、experiment/IMPLEMENTATION-EVIDENCE.zh-CN.md、independent/REVIEW.zh-CN.md、delivery-docs。无持久生产写、实际水、真实Hn或新机制；停止写入。回滚仅弃研究目录。正式协议及发布门依旧。
