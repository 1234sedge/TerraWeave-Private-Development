# TerraWeave A′｜电脑 H1 局地水文权威桥接诊断

**限研究范围通过，整体 HOLD。** 本独立归档不合并、不修改正式引擎或手机候选，不授予源码修改权，更不是可安装模组。父 Git 6618dd4fe242617b7a76853925d4ec779fb42d2c（固定 OB4），源锁 SHA256 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；父源码、测试和历史在提交历史中保留，无需再次上传。

- [实现设计及验收说明](IMPLEMENTATION.zh-CN.md)：仅把已经接受的原 OB3/OB4 机械凝结液量与参考焓作为同一物料的派生诊断，与实际 H0 和排水几何关联。不产生新水，不作为库存累加，不宣称降雨或河湖。原 UNKNOWN 保持，真实开放/未知边界不赋权。第二独立种子验证真实地形几何及原热力拒绝，正热力仅固定黄金种子两试点。
- [独立审查](evidence/reviewer/H1-INDEPENDENT-REVIEW.md)：作者四模式各13,428检查／20拒绝；独审四模式各1,387检查／44拒绝；六项相关旧回归通过。旧47全门、真实游戏、FULL、存档、自然水流、跨JDK仍未验。85分是历史估评，不重新打分。
- [源码](src/tw/experiment/H1DepositView.java)｜[作者测试](tests/tw/experiment/H1DepositGate.java)｜[独立测试](evidence/reviewer/H1IndependentGate.java)｜[源SHA256](JAVA-SHA256SUMS)｜[归档清单](ARCHIVE-MANIFEST.json)。
- `run.sh`：在独立固定父提交 checkout（不是归档分支当前HEAD）上执行 `bash /path/to/computer-h1-archive/run.sh /path/to/pinned-checkout /path/to/fresh-output`，Java21 compiler模块＋Python3＋Bash。`run-independent.sh` 在新独立输出中重跑审查两套gate：`bash /path/to/computer-h1-archive/run-independent.sh /path/to/completed-build /path/to/fresh-review-output`。完整源锁与OB4 class集合不匹配即停，不降门槛。
- 原始大证据及含本机命令路径的日志不公开，保存为 [摘要清单](evidence/OMITTED-EVIDENCE-DIGEST.json) 对应的负责人交付包。公开归档不包含重复父源码、ZIP、class、JAR、凭据、个人信息或存档。此处仅批准的新增研究内容。

下一步先厘清真实水库存与开放边界权威，建立由原库存借记、地表接收和守恒约束组成的唯一事务，再考虑输运。禁止把该只读派生视图累加到人工水箱，禁止改动原固定基线。正式共享源码整合仍须交接、独立审查及负责人批准。
