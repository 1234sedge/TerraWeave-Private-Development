# I1｜同一真实H0的地理输出集成切片（研究、非正式接入）

目标：减少模型堆叠，做现有真实地理上游、有限汇流、假定材料搬运的最小共同运行验证，让Q5后续有明确可用的只读几何与阻断清单。固定研究父 B2b 52dcf316bbe0a254189f32a568cdd952ad2a45ce、H3 80e196cabffcd4d3798c15fdbe3d91f542e4344f、E1-R1 750e63a437def7b5edbfb92daacb43a204cf6e1c，全部原地理核心父 6618dd4fe242617b7a76853925d4ec779fb42d2c。本次采用本地先前归档复现后的冻结源/类；未重新读取远端提交，不声称独立远端树核对。原文件不动，不合并、不变更权限或生产，不触碰PC Q5主基线或世界存档。

## 原源影响地图

B2b真实源码只替换原WorldKey与NonVolcanicMacro两个文件，加HillResearchRule。WorldKey继续完整所有权；reserved tw-style-b2b: + 唯一已锁摘要验证在constructor，原 reference 保留；HillResearchRule.candidateWorld(reference)保持identity/seed/dimension，显式新rules，0.75原地质hill项，只在共同真实宏观calculate路径作用（并非整个西欧方案）。原MacroGrid4、VolcanicMemo、TectonicContext、H0等各自既有入口、源及规则所有权，无第二套地形。B2b此前旧地形、宏/气候/火山guard相关回归已实际验证；不等于本轮重复全部回归。

H3AssumedRunoff.Scope.bind(AirReferenceScope,expectedRevision,Grid)要求完整相同修订、p1、逐列同坐标水UNKNOWN/head空；真实原SurfaceDrainage.analyze生成D8候选，Node.bed保留H0的同一个BedCandidate对象。只有显式 Supply/revision/grid/interval（1/256 world³模型量）才能形成Route诊断。所有未知真实水头和开放边界pending保留，与实际自然水源不相等。

E1AssumedSlopeTransport.Scope.bind同样要求上述H0身份/范围，Scope.source为原Sample对象的只读列表；Scenario假设LAND及活动层，原LandResidual.step受唯一四邻face及收支约束，原EpochSettlement.prepare严格拒绝PROVISIONAL发布。其Diagnostic只可用于研究，不可改变真实H0；改后高程、假定材料stock不可作为下一轮真实权威。H3及E1未新增Minecraft依赖或相互依赖。D8对角属于流向几何，不能作为材料跨面处理；E1的四邻账不替代H3图。

SurfaceContract.VerticalProfile真实测试datum [-64,320), sea reference63；连续顶面合法上边界320（不是可置方块索引）。已有WholeBlocks转换可直接用，禁止自创floor为Minecraft高度；actual WATER UNKNOWN，不把缺head当DRY/sea；真实材料及生态缺输入。AirReferenceScope.sample只读一个完整world/revision与有限列，已有真正H0入口，对Q5只暴露可追溯几何，不产生最终区块/水层/材质。

## 比较与最小选择

A（选）现有三研究模块组成一个隔离运行根。原105个Java（含default-package WorldKeyContract），只2个覆盖，加3个研究实现源→108唯一FQCN。已有冻结模块各自入口直接组合：一次 AirReferenceScope.sample → H3.bind和E1.bind同时绑定精确同对象与修订，从同源读原H0。只新建集成测试入口和诊断列输出，不创建通用生产Facade/API、缓存/owner、风水土求解器。H3/E1情景各自显式，仅独立对照，不能将任何模型结果反馈为另一模块或真实H0权威。执行过程中固定原候选输入与旧默认，单一clean javac runtime（避免多个类路径默默选错旧同名类）、保留旧回归与完整源/类指纹。

B（拒）建立新版通用GeoState，主动把E1输出重写实际固体高度并把H3累计量变成河湖实际水。该方案缺真实材料、自然供水、边界、持久性和地形反馈权威，必破坏H0/下游数据一致，涉及公共接口及重大生产权限，不获当前授权。真实Q5待验证，I1不以虚构游戏输出弥补。

## 固定样本、实际门禁及数值

两原H3/E1地形窗：Gold 6542668978087074185 (20860,-9604,9×9,p1)，42(-9308,-6128,25×25,p1)，共706列；各自old reference、B2b candidateWorld共1412列，新旧有分离full WorldKey与revision。每列记录真实bed/world/coord/stage、MacroPrior原值、WholeBlocks若可用（现有合同）、实际水状态与 OPTIONAL head、真实D8 route/receiver及材料UNKNOWN；H3供4损1/E1厚1 mobility1 alpha .125 sealed（人为闭界）只作为明确情景和单步只读诊断。不重新定义生产规则或保存更改。

实际子Agent设计预验，使用旧冻结B2b完整runtime物理复制，再加H3/E1实际final-classes；逐文件拒绝任何重复目标，共485唯一类（含历史候选gate类），五核心类Class.getProtectionDomain().getCodeSource()同一个物理根。不使用多classpath覆盖。此是先前已编译构件兼容性核验，不替代作者基于108源的clean build（作者实际需另行执行）。实际CoreWindowWitness.java exit0、stderr空：

|窗|旧/新H0范围|发生H0变化|H3/E1共享真实对象核验覆盖|真实cross-rule bind拒绝|
|---|---|---:|---:|---:|
|Gold|134.39443820766377…144.29909968623286|0/81|162（两规则各81）|2|
|42|130.60542070190470…145.66628947680707|0/625|1250（两规则各625）|2|

两窗风格效果0不证明风格失效，因基础hill区域未触发。禁止为追求大差异再搜新种子/窗。预登记B2b以前已实测正anchor（原actual.tsv）：Gold(8192,-11264) H0 138.47537401943222→133.47537401943222（0x1.14f3643935a8bp7→0x1.0af3643935a8bp7）；42(-23040,-10752) 105.05199220611404→100.05199220611404（0x1.a4353d71e3a07p6→0x1.90353d71e3a07p6），均ALIGNED_EXACT，hill20→15，前后差−5。作者必须以旧新同runtime真实走正锚，H3/E1接到变化H0，不需要大窗、不能将单列风格响应当实际水文/视觉改善。

### G6/G7 门

- 构建：原105真实源与选择覆盖的exact SHA、108唯一FQCN；固定B2b取最终overlay，H3取最终src，E1取R1最终src。clean Java21单一根，检查核心class无重复、确认真正HillResearchRule选择；独审重新核类来源，历史测试类和候选诊断类区分。禁止通过加载旧WorldKey让新规则变成无效字符串而仍声称PASS。
- 正例：实际同一个H0 Sample/Beds对象沿H3/E1共享；全WorldKey与完整CandidateRevision及Grid一致（不只同seed或同坐标/高程）。每列source与绝对坐标对齐。H0源值在H3/E1前后逐bit不变；原H3明确供给/损失严格闭合、终端仅pending，E1假设库存正负分账且epoch明确不发布。B2b两实际正锚作用，已知无作用窗仍合法且不能冒称数值增益。真实旧/新双向读取、顺序/cold/replay、同seed不同rules的交替调用结果不串。
- 负例：old/new cross-bind，old供给/情景到new，跨世界/identity、同seed改profile/epoch、非法reserved规则、p1之外或错误grid、不完整注册列/重复列、直接读取不同列、E1未知材料和开放外界、H3缺供给、拒绝将诊断升级实际水/土。不能把“相同数值”充当身份许可。
- 独审核验实际输出，防止重复汇流/材料调用改变source、泄露owner或制造额外状态。所有假定诊断、UNKNOWN及实际未验分开报告。经受控反例通过仍研究非正式可玩；原正式release门仍未执行。

## 对Q5的真实阻断与下一步

I1如通过，价值为已存在上游真实geology→H0以及候选D8/有限材料诊断的同一来源兼容，避免宏观/下游重复不同高程权威。当前可给Q5的是同修订H0固体顶面及原WholeBlocks几何（测试profile，不是确认游戏dimension）、数据来源和路由诊断；真实水位/wet/dry、真实自然P/ET、地下水、真实材料库存、河道/湖泊、腐蚀后的最终高程、土壤/植被及Minecraft FULL确定性/存档/性能仍缺。禁止为“可玩”将模型假设直接写入区块；真实游戏适配者必须确认世界规则身份、实际维度及生成阶段、区块/线程所有权、同一最终固体/流体/材料数据源。旧生成规则和存档不动。此处不应增加I2人工模型；优先PC真正Q5回执、真正需补的最小游戏契约。

## 预验复现与失败保留

目录 source-union.tsv 108条唯一源SHA，SHA256 e4a22c49d5f9d46b74e2c95d32597cd8ca9282deca9d662c77e2ae73fa34d118；runtime-classes.tsv 485条物理类SHA，SHA256 c70288fbe3080ee88be1a19ddda5fdaf3b4d0cc19c5acc2b5136535c3f6f89cf。CoreWindowWitness.java SHA256 a877dd6bc0bbfbe068ddaecd58fc31093a6c8d825dd44c8a0d388434dbc3548b，native.stdout SHA256 f974fdd301a88ab72b69a12bd1b32ff638f7a67221f22cf8944574b99ad37b51。复现：建立单一临时根，将原 tw-style001/b2b/experiment/runtime 的class复制，再将 phase03-h3-study/experiment/final-classes 和 phase03-erosion-study/experiment/final-classes 逐class复制，拒绝目标重名。执行既有 Java21：java --source 21 -cp 该根 phase03-integration-study/design/CoreWindowWitness.java。日志物理root每次不同，非数值结果。首次manifest脚本假设全部Java含tw路径，漏default-package WorldKeyContract→ValueError，后续launcher由于没有classpath而失败；保留 failed-source-manifest 原输出/exit，不是源或候选失败，纠正用default类名之后成功。无新生产代码或历史源修改。设计预验实际证据PASS；实际候选完整build/情景流量/材料复测仍由作者及独审，不能继承预验结论。停止本设计写入。
