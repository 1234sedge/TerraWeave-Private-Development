# STYLE-001 B1｜真实H0配置敏感性与身份合同｜作者实施证据
**研究 PASS（作者限定范围）/ HOLD_NOT_INSTALL，尚待独立审查和负责人批准。** 固定父版本6618dd4fe242617b7a76853925d4ec779fb42d2c、源锁b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；只新增本隔离目录，无生产源码、存档、GitHub写入。已实现的是可验证配置合同和现有H0映射参数敏感性，**Western Europe Natural未实现**。未来16种用户真实区域灵感是PLAN标签，所有17个计划样式都拒绝运行时选择，无实际支持风格或正式新世界默认。

## 配置与身份
- 单一StyleConfigExperiment类；真实PLAN表不可变，future IDs仅规划候选，测试定义与真实产品表独立。Dedicated bounded ASCII LF研究行协议（非生产JSON解析器）：STYLE/1、mode=MIXED_INSPIRED、唯一primary=namespace:id@整数revision；随后0+唯一inspiration=namespace:id@revision:整数permille。配置≤4096字符/≤24行；拒重复/未知字段、未知ID/rev、PLAN即便0、test-only产品使用、跨primary/secondary重复、隐藏字符/CRLF/缺final LF/NaN/负0/前导0/超界等。
- test:legacy_h0@1（304）、test:diagnostic_h0@1（280）、test:alternate_h0@1（292）**仅合成测试定义**，固定identity160、width64。resolveTest先逐项验证ID和version，再规范0与排序；constant synthetic eligibility=1，数学主风格半预算的有界融合式仅测试，同内容映射参数复算一次，不建真实区域风格场。主/次参数组合 actual upper值、各定义content SHA、规范强度、融合/映射/原宏观算法版本、包括datum与epoch进入canonical SHA256。
- Effective是私构造不可变结果，绑定WorldKey.rules=style-b1-test-v1@digest，继承原seed和identity/dimension等，禁止把风格加入seed。两种路径明确区别：(1) 同一个真实 native MacroPrior、旧WorldKey下两个Mapping.revision，属于敏感性诊断；(2) 另行在digest绑定profile的真正新WorldKey采样，要求每点原raw bits/mode同旧域，才通过新映射；跨WorldKey的旧prior/新mapping实际拒绝。旧WorldKey、原Mapping、旧科学试点不动。
- Product解析没有可用style，不能返回映射。旧无元信息仅有限研究 LegacyProof经真实两处冻结高锚、旧datum、旧mapping、真实prior owner与raw oracle签发；另一seed/style和无证明HOLD（此仅研究旧源身份，不是Minecraft存档识别/迁移器）。DEFAULT测试通过实际解析后的zero resolved config运行同一Mapping，逐位与Legacy既有参数相同，不是硬复制旧值。

## 真实预登记样本与数值承诺
实际2 seeds、固定4个17×17、pitch1、含真实冻结fixture：
|窗口（中心）|范围|源|
|---|---|---|
|gold_high 20480,-8192|20472…20488 / −8200…−8184|s1b1-gold-center64-p1.tsv 289真实|
|gold_low 20480,9216|20472…20488 / 9208…9224|s1a-lowland-32-v5.tsv 289真实|
|seed42_high 12288,-10752|12280…12296 / −10760…−10744|macro-grid-native OLD_REFERENCE真实固定中心锚，邻域实际新采样|
|seed42_low −9266,−6168|−9274…−9258 / −6176…−6160|s1b1-42-crossing64-p1.tsv 289真实|

候选固定 **160/64/280** 仅从原160/64/304改变最上部端点24格；相同datum[-64,320)、海参考63、epoch0。非真实西欧配方、无实际山脚或终局Hn限制、不等于海拔/山高150格、未改变地理机制、未增加平滑补丁。用真实源raw值独立验原C1两段差分公式，旧 q=112/252、新 q=88/252（非放大）；macro≤160逐位不变、原海参考相对符号不变，高段下降，真实水全UNKNOWN。各窗口全部样本独立记录，非最佳挑图。
- GOLD高：实际macro在约373.70–379.14；289/289下降，差值约−17.822904…−17.305148格。
- seed42高：289/289下降，约−14.012231…−13.826416格。高锚与冻结OLD_REFERENCE raw bits一致。
- GOLD与42低：各289差值精确0；42低138个低于海参考、151个高于，均保持。legacy/default全部1156逐字bit同。
- 所有1156行，独立实际新Style WorldKey raw/mode匹配，候选映射H0与同prior诊断逐位一致；各窗口legacy与绑定style均真实会话暖批后反方向读、独立2线程部分重叠一致。没有新随机流、按位置特殊补丁、第二生成器/缓存。

## 实际运行与原件
现有Temurin Java21.0.13.1，无新装。最终使用原始pilot-root/clean/classes，隔离候选class编译；final-clean重新javac全部3源成功并与先前14类逐字SHA对照exit0。命令见 REPLAY-B1.sh（从仓库根实际编译与运行，可迁移路径；该完整包装脚本仅bash语法检查，单项实际命令已运行）。四模式作者实际命令：
    D=tw-style001/b1/experiment
    J=TW009/toolchain/jdk21/bin
    javac --release 21 -cp pilot-root/clean/classes -d "$D/final-classes" "$D/src/tw/style/experiment/"*.java
    java -ea -cp "$D/classes:pilot-root/clean/classes" tw.style.experiment.StyleConfigActualGate pilot-root/payload/fixtures "$D/actual-forward.tsv" forward
另外-ea reverse/-da forward/-da reverse，退出码均0。每模式19,070检查、71非法拒绝、1156实采。原始 TSV/模式stdout完全相同；TSV SHA58990c08c62cdb094e4679929f976f34309f42b732bd79bccfc19d1a80d59f01、stdout 7b46fa64b1a2946a551e024f72d115e3983192e8af36fa68e5156f4d6c5e736e。作者actual TSV提供独立视觉组，同已冻结历史大尺度图分开。
- 原WorldKeyContract实际重新执行 exit0 原stdout b3831c89ca73d7014d5cac1ff7f28934e99724263b2c9c2f7595ef54affe92b3、旧26检查。
- 原InitialSurfaceH0Gate实际重新执行 exit0，**22915实际列、348670检查、24拒绝**；原stdout SHA2d2486c10470c12d889dea9efe1d9f2114a0026da20ab01b8b7984e4437b8b82、原完整数据实际 SHAef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650均一致。旧gate未修改。
- verify-parent.py 实际退出0：105源码/43fixture/456旧类、OB1 8、OB2 13、OB3-R1 12、OB4 38类和旧source/stdout SHA一致（旧整项目47+28与OB1–4未在B1完整重跑，重哈不冒充新测试）。
- 起初作者gate javac语法错误（var复合声明），原源和真实compile failure日志保留 failed-author-initial/；修正语法并确保DEFAULT走实际解析后的mapping。实际候选定义未修改以迎合预期，最终原件保存。
- 一轮黄金seed 289列配对描述测试（perf.stdout）：Legacy first 309.81ms wall/302.35 CPU/5,071,280B线程分配；candidate second 50.73ms/50.40CPU/3,262,712B。JIT、顺序、冷暖混杂，不证明性能提升；原始单次样本，不是实际Minecraft P95/P99/MSPT或真实内存峰值。

最终源码SHA256：
StyleConfigExperiment.java 014ef57de987cd05588a7df51edbdfc5eb93701fc5a167495984586b1a62d446
StyleConfigActualGate.java 14cc5250fbc8115a737aa3a17ce8cd4e4edde21233904bf3a2ae5f4abf016d31
StyleConfigPerformanceProbe.java 7a6f635280efa50c778d5a4423494b78fb336614886f1692e7fc7b326b593ae3
14类manifest ed9f1e39c02be22f2519a246f1a3f667e3ec74da6ce2886ddcdda280236f113d。

## 边界与下一步
实际可见改变是已有H0数值映射敏感性，未证明自然西欧，提高美学或真实地形分数的结论无效。无真实河湖/气候/侵蚀/物料/生态/纹理/游戏、无真实第二风格。测试定义的静态融合只是配置和算术测试，无自然混合效果。初始生产系统不改，回滚仅不采用隔离候选；正式world配置、旧存档兼容、完整视觉与性能仍UNVERIFIED。独立review及视觉组另行报告；作者停止写入，等负责人批准，不自行发布。
