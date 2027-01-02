# TW STYLE-001 B2b｜同一真实宏观丘陵规则贯通研究候选，作者回执 HOLD

B1固定版本3e3a3334a8787d96d66f83b152ed526c5adbe6b1，B2a冻结实际数据SHA e2374923e60041206721d79a682692c514ab400fe07e0ded50390cc1949baf86；冻结父核心source-lock b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。B2b设计 `tw-style001/b2b/design/DESIGN.zh-CN.md` SHA5e8db17266faf193dbcc705f1715463284e6161db98616a2376d2fed01796bd0。只在新隔离目录工作、无共享源码、生产工作树、存档、游戏或远端写入。B2a单成分敏感性继续保留；本次不叠加B2a同名overlay。

## 变更与权威

- 新 `tw.core.HillResearchRule` 只登记一个固定研究规则，ASCII/UTF8 LF canonical 的实际SHA15a03b0977671cabc6e2a11d5c872c0d6fb53473367c3f5807243548ad274e7c，规则串 `tw-style-b2b:<SHA>`。只此精确值对应 .75，原其它opaque rules按1.0使用，没有解析任意参数、动态可变registry、seed混入style或新缓存。保留同名旧WorldKey其他行为，仅在隔离overlay构造器加入reserved prefix未知规则拒绝（未知reserved明确失败；其它不属于reserved命名空间的原有opaque字符串不能猜成新style）。`candidateWorld(reference)`只从显式reference生成不同rules且同seed/dimension/identity的新独立研究身份，绝不改旧存档，不能把旧、B1或未知style默认为该候选，不是实际存档存在/授权证明。
- 唯一地理改动处 `NonVolcanicMacro.calculate()`，原hillRelief按原 `hillProv*100*.20` 求出后，如完整 source sediment 世界身份规则精确匹配新研究规则，乘.75。原其它Geometry字段、compose、cap、VolcanicCore、MacroHeight、MacroGrid4、H0数学原样。原标准路径ratio=1时不引入额外乘法。所有真正 normal/raw、climate/planetary、guardedCenter 都经同一calculate；原WorldKey穿过既有真实ElevationSources/SedimentBase及VolcanicMemo nested Scratch，故不会一部分仍读旧style。原full-key缓存姿态保留。新候选 Geometry.hillRelief 是作用后的有效项，不是第二套宏观高度；B2a条件compose证明与新真实center同步。
- H0两owner使用同一实际旧 Mapping(epoch0，160,64,304，datum[-64,320)、海基准63)，而非B1高度压缩诊断。新旧生成revision因完整owner不同而隔离。公开真实MacroPrior与InitialSurfaceH0继续核source身份，不能跨owner使用；旧Macro stage/version字符串留存以保兼容，完整规则身份区别语义。水仍UNKNOWN，无真实海陆/流域、无Weather/OB1–4候选推广。

## 作者实际编译及证据

Temurin21.0.13.1+2。两份初作者门编译错误实际保留（错误引用WaterCandidate及SurfaceContract API名称；改为真实waterHeadY()/完整import，无放宽检查）。初真实门通过后clean class-map显示新增import导致NonVolcanicMacro四旧nested class行号表差异；保留初源、初PASS、精确差文件，将同一调用改用全限定类名删除新增import以避免无关class变化，算法不变。最终4源独立clean重编、13class与初次最终编译逐字节一致。单唯一路径runtime463class，454/456原类逐位不变，只有WorldKey.class、NonVolcanicMacro.class变化；新增7（1规则类、6测试类）。原父保留。
- 4个真实 -ea/-da × forward/reverse 全通过（实际退出0）；最终 runtime-replay 的 stdout、actual.tsv、halo.tsv 都逐位同初真实门（包含clean line-number恢复）。每模式492正常真实点、128真实合法外部halo节点、31920检查、31非法拒绝、20并发独立scope重叠。实际源冷/暖、正反序、两线程及两owner公开批量SurfaceContract.samplePriors、真实H0同一床面全部复核。
- 492为原B2a322逐位原center与候选center双对照，两个9×9 p128区域162点 + 两区域各4个1024 lattice 8点。GOLD和42共310正hill，310实际raw、public Grid4、H0数值确实改变；其余182 H0保留，海基准相对侧0列变化（仅这些窗口代理，不是实际水/陆判定）。原B2a322的raw历史输出及新center 7字段逐点对齐，加全Geometry record逐字段验证，仅有效hillRelief变化。可见火山源值保留，真实新候选complete宏观仍依原核和原core修正重算、原cap。
- 162个真实256和8个真实1024与双owner public格点精确复核，共88点气候支持数值改变（256有85点，1024有3点）；derive到相同绝对1024点的planetary路径与cell1024逐位相同。两owner交叉缓存访问拒绝且正确owner缓存值未污染。实际外部128历史fixture节点从合法planetary parent/corner/stencil派生，新旧全执行外部真实climateNodeY原路径，原值逐位等同历史，新值在这128个点均无差异；未把这些点冒充正效果证明。独立审查额外正效果、故障注入证据由审查者单独报告（作者本门未计入）。
- 两个真实正hill直接guarded center在VolcanicMemo实际产生变化，热memo和旧→新→旧owner切换正确。另两个历史42真实非零VolcanicCore correction点，旧/新各真实命中guarded miss，coreDelta原值保留；作者这两点**未见真实active-core差值变化**，不能据此保证所有火山形态。外halo新值变动及active-core变动在作者固定窗口UNVERIFIED，不等于调用路径未实际执行。
- 31明确拒绝：未知reserved、错误rebind/null、跨旧新WorldKey MacroPrior和Mapping revision、跨grid/climate/planetary缓存。实际原WorldKey规则未隐式改变。

### 有界实际形态诊断（不是产品评分）

见 `measure.py` 与 `metrics.json`。用同样绝对区域的实际H0比较，轴向相邻坡角 = atan(|ΔH0|/水平格距)，只对p1/p128相邻线段，不是整座山坡或真实地形/视觉验收。

| 区域 | H0变化 | 坡角P95（度） | 相邻坡角增加/减少/近似相同 |
|---|---|---|---|
| GOLD p128（81） | 54变，−2.547224..0 | 13.42128→12.67222 | 54/58/32 |
| seed42 p128（81） | 31变，−.186600..0 | 20.13290→20.13290 | 16/58/70 |
| GOLD partial p1（49） | 49变，−1.777761..−1.743223 | 4.37648→4.58234 | 84/0/0 |
| seed42 partial p1（49） | 49变，−.195646..−.194355 | 38.30505→38.29958 | 0/84/0 |
| GOLD/42 strong p1（各49） | −5；平移不降局地极差 | 29.30330/7.80138均不变 | 0/0/84（各） |
| GOLD/42 high p1（各49） | 0 | 5.59905/2.07771均不变 | 0/0/84（各） |

区域排名、相邻坡角与变化幅度证明真实规则已流过主权威，但没有真实西欧地貌分布、自然美观或普遍缓坡结论；不能为了局部效果新增全局平滑。性能未独立量测，不宣称加速。真实MC/FULL/NBT/存档/植被/水文等仍各自HOLD；尤其主工程电脑Q5独立集成，未由此候选接管。

## 全部冻结父依赖回归（同一最终runtime）

实际调用原 `research_entry.py.gates()`，不改父runner或预期：`legacy-complete.stdout` 47个GATE_PASS，结尾 RESEARCH_GATES_PASS count=47；命令组总60实际exit文件，58是0，2是符合历史诊断的编译类型拒绝1（s1a-prior-not-bed及s1b1-h0-not-prior，非错误跳过）。含原H0 22915列/348670检查/24拒绝、完整原climate/volcanic/land checkpoint、旧地表和水文几何研究。全部28原地理证据重新生成、每项SHA逐位一致且新清单等于冻结原清单59638d4b32d985a25ce7469935efde5c7ea222db8688ead1242db47e805fab8a。旧H0 TSV仍ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650。
额外真实旧LocalThermalPilot 4模式每模式1752检查，stdout SHA7d403b9880b43856f3a775f3adb1c4a978b9ee93eaaf7bc5ec023eded46d819b，旧solar、local入口真实重跑与其冻结历史原输出0ec7bc08a1555cec83f7aa97989984bc6d47fad1f9a99a69abe31b124fb518f7/5e8b4078b1d31615f8690a2cb827fa8fbb6ab917d218049c99357eceb4e500ce相同。旧原件锁105源43fixture456class以及OB1–4全部既有源/class/stdout重查exit0，B1、B2a源及B2a运行类464清单检查通过；未声称OB1–4实际在候选新规则下已重新验证。

## 重演、回滚、交付

`REPLAY-B2B.sh` 从归档根目录与固定Java21/Python3重建旧类、编译最终4源、构造单唯一runtime、全新目录执行4模式以及旧47门/28地理/4pilot/solar/local；逐位校验实际旧证据，脚本bash语法检查通过。上述具体命令/脚本子步骤均已经实际执行（未为形式再次做完整wrapper重放）。权威旧环境仍可独立运行，回滚只选用原冻结classpath；没有文件写入真实存档、没有新构建发布，也不指示别人把B2b规则设置进已有世界。新旧world接缝、未生成区块、迁移和正式release都未验。
实际大型旧回归原件位于本隔离legacy-complete目录；归档应保存关键原始stdout/exit、地理清单和完整源码重放入口，不能误公开包含本地路径/运行存档的日志；若省略大重复原件需保留摘要和实际证据原件。

最终SHA：
- WorldKey.java d43028cef23dbde65215ac44b4d2c9f87398879d3a635d0bf8364acd3af65a31
- NonVolcanicMacro.java 09e14241ffa5b2414025fec1eee5e770e15d7bbe38565e6ce827736d05c43f16
- HillResearchRule.java 73fce513293c620a6503fd4a7eebcec5aaee1a5c708f08649976d0be1927a592
- HillRuleActualGate.java 47e819557fbb676ec38c5b5d0a02d2fc99691fda6327d656f30450be7bac9825
- 13类清单 8141e7217c4e4e7019531c25728d62d415db48d63520c959779c2aadd7f85fad
- 463唯一runtime清单 1d3909a7d851e3ac3dfb02e9b29d6bd5b1f3cdb85b2c86616435b762c8037675
- actual.tsv 9f3cc3714755559402e8b12aa6f8dd20c43132c47cf83f165da56531451b17ac
- halo.tsv 4718fc112ff042e8730066c535d7aec29fa3667b8f33409718affd7e1faf7922
- 四模式stdout b1a8b7268e986f50ddb1f40d7a0e064619d90e3744f6040fa93a27676930c557
- 全47旧门stdout a76de63951dd8a49d0c8b7ba8d5b2e1e52bc73467e2a2463ca71f7a9ea60a565
- metrics.json 374b3dc2f1537f8bd5e34e6e3cc6cc4ac5dcb66187c165ea9c3468a3803cc00d

**作者门PASS，仅此研究接口与旧默认实际回归；等待独立复核和负责人处置。正式项目及真实Western Europe Natural未完成，保持HOLD。**
