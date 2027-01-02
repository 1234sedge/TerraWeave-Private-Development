# TW-STYLE-001 B2b 独立验收（研究候选）
**有限真实权威接线 PASS；产品风格/生产/Minecraft HOLD。** 本轮验证统一的丘陵参数作用于真实宏高权威、H0及现行气候/火山依赖，不新增地理机制，不将0.75当作坡度或地形面积比例，不能给产品整体加分。

## 固定对象与最小差异
最终四源见 evidence/final-kernel.sha256：WorldKey d43028ce…、NonVolcanicMacro 09e14241…、HillResearchRule 73fce513…、作者gate47e81955…。实际独立javac --release 21干净编译，13作者class完全同。独立唯一runtime465 class（作者463+两个独审类），454/456旧class逐位保留且只WorldKey/NonVolcanicMacro class改变；105旧源码、43 fixture、456原class逐项SHA锁不变。初版导入行导致4个nested class调试行表改变，作者仅去import恢复原行号，最后重放全部原始行为；初版证据保存。未修改生产主源/协议/远程。

候选规则完全固定 tw-style-b2b:15a03b0977671cabc6e2a11d5c872c0d6fb53473367c3f5807243548ad274e7c，实际canonical SHA重算。WorldKey只拒绝此新保留前缀下非精确ID；所有旧既有其他opaque rules仍1.0。相同seed、id、dim的新WorldKey.rules不同，只原hillRelief乘.75，非保留旧路径连乘1都不新增。真实src.sediment.world贯穿normal/climateNode/guardedCenter共同calculate；原compose/cap、独占缓存和火山引用源未复制。旧WorldKey/新WorldKey宏memo、climate、planetary reuse交叉拒绝；VolcanicMemo全owner切换刷新并可复现，H0完整profile/revision仍禁止跨prior。规则不是授权凭证；构造任意合法WorldKey不是实际存档存在或已迁移证明。新保留前缀对任意历史未知真实存档未实测，产品需独立存档创建/加载及规则持久化门。

## 实际独审
634个冻结唯一两seed实际点（原B2a全部、260余新旧grid fixture），4模式-ea/-da×forward/reverse，各33,464检查/18非法拒绝；4线程并行独立session实际28点，对照旧/新顺序结果。全部输出逐字节一致，SHA fab8b1b3b48aa0703f6177bc0d5bb1e3f16bb9a80d30bccb6e71b7eb7c8fffc9。旧B2a实际381条×5字段=1905、原native grid924、native full/guarded/core168字段均逐bit/枚举精确与固定证据。新真实Geometry除hillRelief之外的25+数值分量按原旧值位级比较，独立重新计算海岸bell、原有合成、cap、grid插值（包括exact/volcanic/linear/bilinear）及原H0数学式，最大绝对误差5.68434e−14g。

138实际hill/center/raw变化（Gold65，42共73）；139 Grid变化（66/73）；原H0映射160/64/304保持不变，228个合法整数列87实际H0变化、全部水UNKNOWN且head空。现测Grid差−5..0g，两seed634网点没有跨63参考面，不等于真实海域不变，也不是地理全域保证。海岸bell依赖依旧实际重算；显火山39点有6个完整macro变化，原显火山增量分别逐位不动，允许原核心修正随基底真实变化。16个真实core核算、18个真实descriptor中心回执，其中2个候选guarded中心实变；独立枚举真descriptor及连续核心权重、以真实中心新旧合成验证共享路径，core数值独立重算最大误差0。具体反证42(7680,-7424)：hill3.63661154，原core−1.152555788→−1.123540830，原full71.806831980→70.564139454。新算法在真实中心与核心修正上都生效，不是末端高度裁剪。

现有climate 256/1024真实36个内域支撑点，23变化，新/旧和各自公共直接raw完全同。128个冻结外域（两seed）planetary真实许可支撑原值精确、均未激活hill；补充一次预定32合法边界parent（每seed16，固定±X、8个Z），确有6个真实guarded+full同步变化，5个无额外core/显火山的full=capGuard旧新逐位，另Gold(ox=-117188,oz=2048)完整full≠guard且两者实际响应。合法外域节点不是普通Point，公开Point全部拒绝越界；候选cache复取一致。真实typed exterior的故障注入1次（故意缺失motion，非自然缺失）返回UNKNOWN、未缓存，清空故障后同一owner恢复原新值。固定32搜索不继续扩大，6活性证明外域真路径。证据 extra-exterior.tsv/final-exterior.tsv 全同，SHA412de0b58128df705f7185bbbc3cddec3797a07d9d2196934344d0ef3fae1254。

## 旧权威与限制
最终唯一runtime八项旧门实际exit0且stdout与冻结文件逐字节一致：WorldKey(26)、macro owner(82)、public grid(3110)、climate A2(8420)、planetary A2c(31738)、full macro raw(885)、visible volcanic(592)、H0(348670/22915列/24拒绝)。合计393523检查；H0实际TSV SHA ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650，完全等于原文件。作者gate最终独审重放同一固定B2a TSV及fixture，492 sites、31920检查、31非法，stdout、actual.tsv、halo.tsv全等于作者留档。作者固定区域的310点full/grid/H0有效变化、88气候支撑变化；其固定128旧外域零作用，由本独审额外六真实活性点补足。实际候选不是只标签或末端高度。
初次独立调用H0已预建目录导致FileAlreadyExistsException、作者gate则要求目录已存在，首试相反动作导致NoSuchFileException；两次真实exit1均留证，按原接口正确重跑exit0，不改任何测试。独立初版runtime的额外4个nested class调试行号不符锁也已记，最终确实仅2个旧class变化。

研究边界：无实际地质风化/地下水/实际河湖/生态/材料/LOD/NeoForge FULL/游戏存档/性能证据。未复跑完整历史47+28与OB1–4全过程；旧版具体回归不等于新世界实际MC成功。此候选有限研究功能已具真实统一接线；完好保留旧规则，下一步应优先一个能进真实游戏的最小适配切片，不继续无穷研究单项。维护西欧style为待实现；不能把地质系数25%宣称艺术、地貌或局部坡度改善25%。任何正式核心整合/发布必须电脑Dot/Codex独立审查、负责人批准，当前研究HOLD。独审结束停写。
