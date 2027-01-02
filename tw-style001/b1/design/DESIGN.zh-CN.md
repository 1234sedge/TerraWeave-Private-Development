# STYLE-001 B1｜隔离配置接口与原生 H0 单参数灵敏度试验预登记

授权：本轮 B1 为隔离研究，不修改生产源码/旧存档/历史门禁；只验证轻量风格配置身份与真实现有 InitialSurfaceH0.Mapping 单参数可控性。Western Europe Natural 首个产品风格尚未实装；mixed/inspired只在产品方向元数据，禁止宣称融合、地貌、天气、植被、真实分布已完成。源固定公开研究提交6618dd4fe242617b7a76853925d4ec779fb42d2c，源锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。Stage A 已实际核验115/115固定源码及锁文件。默认原始科学链（含OB1–4）和历史测试证据必须原样。

## 1. 输入冻结（在候选结果之前选定，不据实际图像继续调参）

原计算接口 core/tw/surface/InitialSurfaceH0.java L29–71 构造已有 Mapping(profile,epoch,identityThroughMacroY,transitionWidthY,upperCandidateY)；L82–113 sea-relative C1 transfer；L140–145 真 prior来源检查。候选只改变 **upperCandidateY=304 → 280**。常量 identity=160、transitionWidth=64、VerticalProfile min=-64|maxExclusive320|sea63|version S1a-test-overworld-v1、epoch=0、绝对坐标/既有采样方法不改。q 值从112/252=0.4444444444444444变88/252=0.3492063492063492；终点压缩差24格（原始宏观上限444处），不能当150格相对山高或真实可玩世界的上限，亦未证明产品风格优越。

设置该幅度是为检验足够可辨认而有限的单项灵敏度，不求当地最佳形态；不接受本轮追加第二种参数组合，不将其他风格的任意地形图拼接/混合。不改原raw宏观、板块、海陆、火山、尺度与气候物理。

四个固定17×17，p=1，z-major、绝对X/Z格点，1156个采样场景（每窗口289，两个seed，每seed578）。无样点替换或挑选：

| seed | 窗口 | x含端 | z含端 | 既有证据与预期 |
|---|---|---|---|---|
|6542668978087074185|Gold 高部|20472..20488|-8200..-8184|旧s1b1-gold-center64-p1.tsv中289点，全部macro>160；中心(20480,-8192)亦为macro-grid-native旧参考。应全部明显降低|
|6542668978087074185|Gold 低地|20472..20488|9208..9224|旧s1a-lowland-32-v5.tsv中289点，macro66.88..67.28；应全部逐位原样|
|42|独立高部|12280..12296|-10760..-10744|macro-grid-native.tsv OLD_REFERENCE中心(12288,-10752),原macro338.1526706248281；真实周边在本轮通过既有入口采样。应有明显降低且每点不得提高|
|42|独立海岸过渡|−9274..−9258|−6176..−6160|旧s1b1-42-crossing64-p1.tsv中289点，全部macro≤160，138点低于海面；应全不变且海侧逐位语义保持|

冻结数据来源复核使用历史 fixture 的 SHA256 原件及 native MacroPrior 的真实源 mode/数值对照，而不是把 fixture 中的高度作为新权威输入。42高窗口中心有已冻结真实参考；其周围288为同一实际入口获取的新研究证据，不冒充历史冻结旧列。

## 2. 真实预研（只旧核，不是B1实现验收）

真实JDK21既有class，使用原 samplePriors→InitialSurfaceH0.generate，在同一真实MacroPrior对象上应用两个Mapping，确认唯一参数差。直接运行命令：

    TW009/toolchain/jdk21/bin/java --source 21 -cp pilot-root/clean/classes tw-style001/b1/design/NativeMappingProbe.java

实际 stdout/stderr/exit 保留在本目录。退出0，stderr无内容。先前JShell一窗返回正确数值但退出时Java prefs目录锁失败，后尝试/dev/stdin 源文件启动因非法seek退出1，均不算清洁验证；以最终独立source-run真实 exit0为具体数值预研。未重编/改母本/授权候选源码。预研确认：
 
|窗口|实际raw范围|实际差值候选−原版范围|改动列数|低于/等于/高于海plane|
|---|---|---|---:|---|
|Gold高|373.7040510024023..379.140490869803|−17.82290389236215..−17.305147714514533|289/289|0/0/289|
|Gold低|66.87687284113345..67.27632434331535|0..0|0/289|0/0/289|
|42高|337.1773713940818..339.12842566946057|−14.012231016139083..−13.826416323245866|289/289|0/0/289|
|42 crossing|44.732891818293346..88.82679400980028|0..0|0/289|138/0/151|

高部真实中心基线→候选：Gold 274.0121152540545→256.43809055675706；42 256.9567424999236→243.03744053565424。1156实源全部得到床面，所有水态仍 UNKNOWN/head absent。该预研不调用开发者候选配置代码，不替代独审，不声称视觉/真实游戏性能/西欧风格。

## 3. 轻量配置身份建议及通过标准

最小独立配置层，无通用配置框架、新缓存、动态风格每列重解析或外部库。不可把计划目录中 Western Europe Natural 的产品条目标为真实 ACTIVE。允许仅在隔离测试 registry 中启用两个研究 mapping ID：原版 LEGACY_VALIDATION 和 TEST_ONLY upper280。有效配置用稳定命名空间ID、schema/version、canonical有效值（明确浮点编码；例如 Double.toHexString，字段有固定顺序，UTF-8无locale差异）与冻结源/当前算法版本构造SHA256。不得用可变显示名称、input key顺序或对象hashCode作为规则身份；摘要只是身份，不是批准/真实性证书。对于缺少风格配置的旧世界，只在明确验证的旧参考 token/receipt 时复用原规则+160/64/304，未知来源一律HOLD，不假定所有无配置世界都是原版。外部请求未经确认/未支持的ID/非法数字/未知schema/重复字段或不可兼容组合拒绝；元数据中的研究状态不得绕过真实 gate。

两个路径分开验证：
- **同MacroPrior差分（研究试验）**：为隔离唯一物理参数，维持原 WorldKey(identity09-public-macro-map,seed,overworld,reference)、同VerticalProfile和epoch；两套Mapping的CandidateRevision由于参数不同自然不等，取同一实际原prior（真实合法），比较宏观/原始数据按位一致、H0差异仅由现有Mapping产生。
- **新规则绑定（身份试验）**：如候选接口支持将有效配置摘要写入新WorldKey.rules，用该完整world重新获取合法真实 MacroPrior、同核计算；不能将旧WorldKey的prior改写、注入或复用为新实体。数值地理仍由同一seed公式产出（对照原始几何/模式），完整WorldKey/revision不同且跨旧/新、不同seed/identity/dimension、不同epoch、非法摘要均明确拒绝。旧存档不迁移、不保存新规则，不修改CheckpointCodec，不伪称Minecraft persistence。摘要稳定性、顺序规范化、字段变化必须改变身份；两个相同有效值的合法等价请求得同一有效摘要。旧规则引用原reference（保留旧字节），不随新功能加后缀。未来若加入新规则世界旧存档未知版本不得自动迁移，待独立授权。

仅元数据写入与真实 test mapping 执行分离。产品主风格、可选地域融合及强度为计划字段，实际没有实现可用地域候选时必须显式未激活/拒绝运行，而非静默当原始地形；不把地理形态和天气/河流/森林伪造为已有支持。Configuration resolve 一次，immutable mapping 和有效规则后续天然随owner/版本，不重复为每个列计算摘要。

## 4. 数学与数值门禁（单独合成测试标注）

原映射在 h≤160 时恒等；160<h<224 为旧C1多项式（用 t=(h−160)/64），导数 1−(1−q)(3t²−2t³)，在224及以上斜率q。两边 q∈(0,1)，导数始终处于[q,1]，因此单调、不可放大一维垂直差；在160、224拼接函数值和一阶导连续。在sea63下完全恒等，候选−基线在 h>160 非正、444处−24，只有近join小信号可能被double舍入成同值，不强制ULP增加。只证明H0函数性质，MacroGrid4插值、真实方块坡度、整体山脚角度仍未被证明。

候选接口复用原函数的检验：
- 使用老 gate math 的采样规约扩展独立测试，不修改原gate；对[-56,444]每1/16步合计8001个合成 scalar 分别用两种mapping取值，比较独立公式（同原浮点算术顺序可做到位级），保范围、严格单调于正常采样间隔、候选≤原版、低段包括sea逐bit同值。源输入必须标为测试scalar，不能构造伪造MacroPrior；如果直接私有mapPrior测试不可达，可在同包候选gate访问原package-private，或用受控非生产测试手段，不扩大公共入口。
- 合成端点及其前/后1 ULP（-56,63,160,224,444），拒绝非法macro域/NaN/∞，许可正常样点非放大，ULP近邻只要求非降且不声称全 double 严格可分。444上端恰好304/280；terminalSlope bits=112/252与88/252。检查C1 left/right derivative at160/176/192/208/224 用eps=2^-10和独立解析参照，原门限2e-5；不得放宽原有门限。未知prior保持未知：原gate的OptionalDouble.empty检查可复用。实际候选超出有效输入不能生成数据。
- 如候选接口能力限制无法运行完整合成门禁，明确 UNVERIFIED/HOLD，不把已证明导数直接算实际候选通过。

## 5. 真实差分与确定性预登记

主试验全四窗1156绝对列，逐列采样真正owner和同prior两mapping，保存 full seed/x/z/sourceStage/sourceVersion/mode/macroY raw bits/bed/水/候选revision、exact H0 raw bits与差值；低段全部位级；高部两seed各至少一个可辨变化、依据预研预计各289；实际负值不可任意截为“好看”，任何正增高拒绝。所有已有数据必须与原fixture（上述可直接查）逐项位级，旧baseline按独立公式逐项位级、真实H0共同discretize语义/水UNKNOWN（不创建water state或head/真实湖河）。每个实际邻点的H0差不能大于原始macro差绝对值（仅浮点容差，建议8 ULP的差值/端点预算；同时报告最大真实地理坡度变化）。保存命令、stdout/stderr、exit0、SHA和样本计数，不只报汇总。

独立并发/ownership/order：每个seed至少高+低窗的完整cold forward，cold reverse（对同坐标结果排序比较），同一线程持有真实TectonicContext.Session with macroHeight warm forward→reverse，真正两工作线程分别持有各自Session/批采样，在两窗口中预定中心8×8部分重叠/反向处理，检查每列确切原始位/完整rev/状态。不能把Session跨线程共享。如承载同一候选配置对象，其 immutable 对照保持按位；没有新风格缓存。新旧不同rule owner,其他seed/world/dim/epoch/revision/坐标的错配测试必须拒绝；老实际 prior、H0 Mapping 旧配置相同，旧所有权规则不变。超范围预算/不支持地域组合失败必须明示。旧 H0 gate 完整历史 22915/348670/24 及锁定必要门禁根据适用性重跑；原件 SHA 检验不等同于实际新构建/测试。旧OB1–4 binding和科学profile 不改，设计隔离的B1不得调用旧OB4当成新风格天气；如相关门禁未重跑说明原因和UNVERIFIED，不放松历史质量标准。

**独立性能诊断**（用户既有一轮一seed）：Gold固定高+低578真实先验，同一进程先固定一次warm-up、再一次对照原/candidate计算，使用 monotonic wall_ns 计数，分别记录配置resolve一次/实际sampling或明确只测映射/投影时长与列数量/输出checksum；不要因bulk sampling吞没配置开销而声称0成本；如果基线过短/抖动大，记为“不足以断言无退化”。代码结构上仍同一Mapping O(1)、同一宏观采样次数、每次世界或评测配置一次，无新增全局状态，不能保证真实服务器TPS或P95/P99。采样/证明相关性能放本次实测的范围内；不反复运行性能调优。Minecraft真实FULL、存档迁移、视觉、美观与功能性西欧验收均未执行/HOLD。

## 6. 失败与停写

任一真实根因/identity/legacy rawbits/候选边界/unknown语义失败，保留失败日志与原固定参数，停止发布；不要因样点不适合就替换窗口/种子，亦不偷偷改变upper或基线。仅候选隔离代码和测试/证据可回滚，原锁源及历史结果不动。独审独立重现实际入口、计算C1导数和两个seed逐点映射/身份差分。报告区分合成数学、真H0采样、配置身份、真实MC尚缺。完成本轮仍只研究HOLD；最早可宣称的是单参数接口灵敏度已验证（若候选通过实际独审），不是Western Europe Natural产品预设、美学提升或完整版生成。
