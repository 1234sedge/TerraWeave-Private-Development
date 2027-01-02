# TW-STYLE-001 B2a｜独立严格验收
**裁决：PASS（仅有限条件中心合成研究）；生产、正式风格、Minecraft均HOLD。** 未发现本轮授权最小支路的阻断缺陷。不批准将其当真实风格启用。本报告不产生美观/真实性/工程总分，也不能证明实现西欧预设。

## 1. 固定对象、调用路径、来源与权限
实际读取原 NonVolcanicMacro、MacroHeight、MacroGrid4、VolcanicRelief、PairCrust、TectonicContext。固定源锁 b3c5746…（完整 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3）；105源、43 fixture、456旧 class 重新核逐个SHA256，全通过。作者候选：
- overlay NonVolcanicMacro.java 36cb739fa4d6c16992ffa8d81997fe44ab3590c37a88674cd6ec85f1fb6092f7
- HillReliefExperiment.java cc77fed3a5edae5b905d93e4b3907578651ac1cd2a0cd3d2ab04507067f46514
- HillReliefActualGate.java b43106e71fc06dff006e54d9a709f47558859f4b3aedc7177079e719e24b41de
独立 javac --release 21 重新编译以上及独审probe，作者13 class全部逐字节匹配。唯一独立runtime 468 class = 456旧+8作者新增+4本次独审; 455旧 class逐位不变，仅overlay NonVolcanicMacro.class变化。原目录及锁文件未改，runtime无重复类定义或隐藏旧classpath。详见 evidence/locks.json、final-sources.sha256、final-compile.*。

原链路 normal/climateNodeGeometry/guardedCenterModel → compose → MacroHeight.complete → 真实火山/既有宏cap → MacroGrid4 → H0。旧 compose 签名仅委托 factor=1.0；新 overload 改一项 hillRelief*factor 后同源重算依赖 coastGate/coastRelief。原基底、浮力、坡岸、构造岩性及原始所有几何输入未改。本方案只消费真实 MacroHeight.Sample 的 nonvolcanic center（显火山项=0）；不会产出新 MacroHeight.Sample、Grid4、H0、气候、火山中心或水文回执。HillRelief 本来是地质门控的正向旧幅值（<=20g），并非真实风化/物料侵蚀。旧 mountainDelta代数实际上0，未误改其伪旋钮。

Scope仅固定两seed及完整legacy identity/dim/rules，允许1或.75离散比较。真实样本构造私有、合法调用公开TectonicContext获取，错误owner、null拒绝，完整source归属验证通过。实验digest绑定父提交、source版本、算法与系数（同配置跨seed相同），世界身份仍由完整source WorldKey独立约束，不能单用digest作世界ID或存档迁移凭证。该结果不可当宏高度样本；不宣称反射恶意代码安全边界。UNKNOWN_SOURCE分支静态有明确空输出，但本次381行全部有真实RESOLVED来源，未实际构造未解析来源，标为**UNVERIFIED**，不伪造样本。

## 2. 独立预登记、真实执行与数值反证
PREREGISTER 先冻结旧native56行（Gold/42全部标签）+两处p1 5×5窗口，共106真实点；保持原始旧source baseline.tsv。额外从旧实际海岸/盆地/可见火山锚固定±256/512邻域搜索275行，完整保存，不仅选成功点。共381记录，368唯一坐标（13 overlap保留）；Gold230、42共151。非作者相同测试。独立 runtime -ea/-da×forward/reverse 四次各exit0，各2809检查/24非法拒绝，4线程独立Scope采样重现35点（step11），更换顺序、反复调用不污染旧raw与grid。全部四份stdout逐字节同SHA256 998bd5ce23e94d3435d7b3fc9295580937d46c9b1bcbdf5a29185ba9f0cb83cb。近边界输入测试 nextUp/nextDown、NaN、无穷、符号零、非法系数、异seed/identity/dimension/rules；旧合法源不受影响。

独立 Decimal90 oracle 不复制地质算法：直接读取原始几何所有分量与既有源noise数值，独立求旧与新base/tect/detail/海岸bell门/岸起伏/center/非显火山center 共5334标量；最大绝对center误差3.95110e−14g，coastGate误差2.213e−16、coastRelief误差3.338e−15g。零作用项278记录所有组件逐位不动；103激活（Gold48、42共55），实际中心差−5.000000000000028至−1.2477483579687e−6g；微小端保留真实非零，不冒充宏观改善。原raw/grid/mode1143项全部位值/枚举原样；旧native56 raw与历史fixture逐bit同。

重要反例：真实hill与海岸门共激活23条；已经证实直接用最终高度−.25*hillRelief是错的，最大差0.135143472448694g。Gold(-4608,-22272) hill2.9646924，gate .54186546→.54898688，center差−.70577882（不是−.74117310）。42(7168,-8192)实际共激活；42(7936,-7168) hill4.17702872，gate .00131905→0，center差−1.04271896，按独立oracle正确。样本中旧/新center海datum63侧无变化，但不能外推整个海岸或真实水域。14条旧显火山记录包含4条源中心hill变化（均42）；真实 full raw/grid仍原样，说明隔离有效，不是已成功调整真实火山/风格。全部coast witness、数值误差、old/new输出见 evidence/oracle.json（SHA256 5f3078a565b01f3f1023a75ad8bc1aced8c97a4947f9f7017548a1c6f7aebee8）。

作者独立复跑最终唯一runtime、正确macro-grid-native.tsv实际输入，322实际点/6227检查/19拒绝，stdout及TSV完全等于作者留档（含两处由独审事先发现的coast正例）；8原历史anchor精确。初次误传volcanic-visible-native作为作者gate输入缺少OLD_REFERENCE锚，实际exit1，失败日志保留 evidence/failed-invocation；纠正后exit0，不修改门禁。旧wrapper首次Bash语法错误尚未运行任何测试，修正记录保留。

## 3. 旧权威回归（实际执行，不以编译冒充）
最终唯一runtime重新实际执行、全部exit0且stdout与旧冻结逐字节一致：
- MacroOwnerActualGate（82检查）、MacroGridGate（3110）、ClimateSupportActualGate（8420）、PlanetaryHaloActualGate（31738，含原边界/halo）、FullMacroRawGate（885）、VisibleVolcanicGate（592）。
- 6门合计44827检查。实际 raw/grid/climate/火山路径仍旧权威，不把未接入新算法的旧输出称作新地形验证。
- 此次未重复完整47+28套旧回归、OB1–4全过程、真实NeoForge FULL、游戏、性能；禁止声称它们已在B2a获新实测。H1与B1及冻结旧核未改。

## 4. 真实局部形态收益有限，无减坡或西欧证明
独立解析作者真实复跑7×7窗和p64 transects（evidence/nearby.json）：强hill=20两个窗口整体下降5g，但局部起伏range仍4.839383/1.104426g，实际斜率近位级不变。Gold partial window原range1.04231235→1.04300282g微增，84邻边中42增/42降，最大邻差变化0.00021413g；42 partial原5.03362746→5.03233619g微减，84邻边下降，最大0.00017211g。四个partial p64 transect中三range小下降、一小上升（不是全面平缓）；两处真实高山窗口全零变化。有限真实地质分量敏感性确立，但不表示丘陵面积、山地比例、坡度均降低25%，不能证明西欧自然绿、轻松生存、视觉或玩法改善。不能为增加位移强行降低别的底层分量。

## 5. 下一步/停写
从研究算法到实际风格，应独立批准统一 macro normal/climate/guardedCenter 所有路径的作用域、完整WorldKey规则及缓存隔离，而非把本次结果直接塞给H0。遵守主工程单一writer；不复制风格专用地理内核、不开硬地区线，不遗弃旧世界规则。因B2a无真实水、生态、地表材质、地形终端或Minecraft适配，本次绝不增加产品完成分数。V2.0优先早期真实游戏的原则下，应把条件试验及时交回、避免新的复杂模拟链。无远程、主源码、协议或旧状态写入，独审停写。真实后续由电脑Dot与Codex独立审查、负责人批准。
