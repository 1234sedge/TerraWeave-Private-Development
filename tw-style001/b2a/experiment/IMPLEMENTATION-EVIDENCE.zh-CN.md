# TW STYLE-001 B2a：真实宏观丘陵项有界敏感性实验｜作者回执 HOLD

范围：父提交 `3e3a3334a8787d96d66f83b152ed526c5adbe6b1` 的 B1 研究，原地理父 `6618dd4fe242617b7a76853925d4ec779fb42d2c`。设计锁 `tw-style001/b2a/design/DESIGN.zh-CN.md` c034c32674686e52fe2d1d707e0b7592e2ccba3f81fc2cd1eaae5ba4e3d1a75f。B2a只研究既有地质丘陵项控制能否经原组合核正确、有界、可复现地改变真实非火山中心参考高程；尚无西欧实际生成预设。不修改共享、生产源码、现有存档、远端或B1。作者通过后停写，由独立审查决定专项结果。

## 最小修改与身份

- `overlay/tw/geo/NonVolcanicMacro.java`：复制冻结文件仅一个方法签名和一项参数化差分。原六参数 `compose(seed,x,z,g,hs,arcV)` 调同一七参数核 ratio=1.0；新增研究入口 ratio=.75，仅 `hillRelief*ratio`，原其余求和、地质/isostatic/区域噪声及 coastal gate/relief 算法保持顺序。没有第二套合成、没有新世界噪声、无全局平滑/海拔上限改变。不存在改 MacroGrid4、H0 或气候 support 的候选输出。
- `src/tw/geo/HillReliefExperiment.java`：唯一公开研究 scope 绑定真实批准 legacy WorldKey（两个种子、identity=09-public-macro-map、overworld、reference）、不可变1/.75参数，不允许调用者传入任意地形、坐标或高度。接受实际原 TectonicContext.rawMacro 返回的私有构造 authority receipt，并核全 world/source stage/version/position；未解原源返回 UNKNOWN_SOURCE 且没有候选/基线值。当前固定窗口均已解，实际未解源到达该分支**UNVERIFIED**。候选只从同一真实 Geometry 重调用无可见火山中心 compose，绝不造第二个 MacroHeight.Sample。证明原 centerBase 与新默认完全相同且非有限数失败。结果状态 CONDITIONAL_CENTER_DIAGNOSTIC，摘要绑定父、核版本、因子和零可见火山加项；它不是新的WorldKey.rules、生成器合约或已支持的产品style。相同配置跨两个seed的digest相同，真实source owner依然分别绑定。
- 原丘陵源由真实 land/crust/suture/uplift/craton/sediment/mountain 支撑，不新造 hill mask。当前 `hillProvince∈[0,1]`，已有 `hillRelief=20*hillProvince`（原乘法顺序不改），因此候选直接丘陵减量0..5格；海岸项依赖重新计算对应 tect 后的 bell 和原 noise，净center变化不强制等于直接减量，也不承诺全世界不改变海陆或坡度。land 是旧proxy而非实际水/陆分类。

## 实际测试和检查

Temurin21.0.13.1+2，最初用冻结456 class依赖编译3源；后同3源一次 clean compile `javac --release 21 -cp pilot-root/clean/classes -d .../final-classes ...` exit0，13 class逐位与初编相同。复制原冻结456class到独立 runtime、以最终13class覆盖同名并添加新类；唯一classpath为runtime，**不存在第二个同名核心类被加载**。464 class中455/456原class逐字节一致，唯一原类变化tw/geo/NonVolcanicMacro.class，新增8（隔离experiment及测试）。原nested 4类逐位不变。清单及正反向验证参见 `runtime-compare.stdout`、`classes.sha256`、`runtime.sha256`。

实际4模式 `java -ea/-da -cp .../runtime tw.geo.HillReliefActualGate pilot-root/payload/fixtures/macro-grid-native.tsv .../mode.tsv forward/reverse` 全exit0；先前overlay优先classpath输出也全一致，再在唯一runtime重演得到完全相同TSV/stdout。
- **322真实列（原预登记320 + 两个独审事先从旧核找到的coastal对抗附点）**。6个7×7 p1窗294列；两部分hill支撑中心各12个p64十字剖面24列；海域、实际有可见火山对照2列；Gold(-4608,-22272) 和seed42(7168,-8192)独审coast正例另2列。两个种子均实际执行，没有挑选候选最美区域。
- 8历史native原锚raw逐位核对；冷、预热反序的完整 actual source、旧control、新结果逐位相同；34重叠列由两个独立线程分别实际重采样并精确复核。每模式6227检查、19非法拒绝。含因子NaN/Inf/近邻/非法, cross-seed/cross-owner/cross-rules, null/错误world。
- 222实际hill正、100零。100零的完整 Components 原样。7点实际coast依赖变化；1点真实raw带可见火山，实验依旧只比较其非火山center，不冒充最终raw。两个额外coast对照验证：goldhill2.96469241，直接−.74117310，coastRel+0.03539428，净−.70577882；42hill5.17373999，gate .30232303→.27685268，coastRel本点不变，净−1.293435。清楚展示重新合成不等于盲目减一个高度常量。
- 实际数值摘要（格，非最终地形）：

| 分区 | p1中心窗候选－原范围 | 解释 |
|---|---:|---|
| GOLD strong | −5...−5（浮点28e−15级） | 全窗hill=20饱和，极差不变；整体平移不意味着坡更缓 |
| GOLD partial | −2.51954...−2.51768 | p1极差反而微增0.000690；p64横向变化−2.65697...−2.15683，纵向−2.50549...0 |
| GOLD high | 0 | 49控制列完全不变 |
| seed42 strong | −5...−5 | 全窗饱和整体平移，极差不变 |
| seed42 partial | −.195655...−.194364 | p1极差微减0.001291；p64横向−.194066...−.116223，纵向−.176453...−.0000249075，coast被重新计算 |
| seed42 high | 0 | 49控制列完全不变 |
| GOLD海域proxy负对照 | 0 | 非实际海陆/水源证明 |
| seed42可见火山对照 | −.01433621 | conditional center而非真实raw/火山形态 |

**不打美观分、不声称整体平原面积提高或真实坡度普遍下降。** 该地质项的有界参数敏感性已实际可观测，下一阶段需独立批准真实权威路径及范围，统一 volcanic guardedCenter/query/core、MacroGrid4及climate/planetary支持；下游地表、水文、侵蚀、植被均需要一致revision重新计算。B1的上段压缩诊断未用在B2a。

## 原权威定向回归（唯一runtime）

实际旧入口（全部exit0、stdout逐字节等同pilot-root/clean/gate-logs）：
- WorldKeyContract：26；MacroOwnerActualGate：82，0违规；MacroGridGate：443点/3110。
- ClimateSupportActualGate：8420；PlanetaryHaloActualGate：31738；VisibleVolcanicGate：592；FullMacroRawGate：206点/885，3正1负core，11 guard-cap差异均保持。
- InitialSurfaceH0Gate：22915真实列/348670检查/24拒绝；重新生成实际TSV SHA ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650，完全等同B1和冻结父原件，所有旧水UNKNOWN。原H0 stdout SHA 2d2486c10470c12d889dea9efe1d9f2114a0026da20ab01b8b7984e4437b8b82。
- 原历史源/fixture/class以及OB1–4 source/class/stdout锁在B2a前后由B1 verify-parent.py实际重查、exit0、输出相同，原B1三个源SHA也保持。锁核对并非重新执行全部47+28、OB1–4全门。实际Minecraft/FULL/NBT/GameTest/真实存档/全域海陆/流域/生态均UNVERIFIED。本轮不额外性能测试，不声称加速或无性能退化。
- 旧同名类存在于冻结父的原始目录，仅编译依赖与回滚；实际最终验证runtime仅有一份新版。没有合并旧新版权威或写运行时全局配置。

## 重放与回滚

`REPLAY-B2A.sh` 从仓库根可用Java21与Python3验证原件，重新生产冻结类、编译3源、组装唯一runtime、执行4模式新门和8旧门、比对全部关键SHA和输出。脚本语法检查exit0；对应具体命令均真实运行，本脚本自建父全流程未另重跑（避免无意义重复）。恢复原固定classpath（pilot-root/clean/classes，未改动）即可取消本隔离候选；没有存档或远端需要回写。若正式实现真实Western需要另行权威设计和真正产品验收，本候选不能直接当发布包。

## SHA256（最终作者源、关键输出）

- overlay/NonVolcanicMacro.java: 36cb739fa4d6c16992ffa8d81997fe44ab3590c37a88674cd6ec85f1fb6092f7
- HillReliefExperiment.java: cc77fed3a5edae5b905d93e4b3907578651ac1cd2a0cd3d2ab04507067f46514
- HillReliefActualGate.java: b43106e71fc06dff006e54d9a709f47558859f4b3aedc7177079e719e24b41de
- 13类清单: e8ac38f3428fabc70d164fc0224b39faa8e321dcb28caf9e386977e6add67d7e
- 464唯一runtime类清单: 77944210cdc5ec4018516db283a4148893dae6be8ec2038a57f9e92a384441c9
- 四模式stdout: 2f79deae8a9393a9e75fa15b2cc82a8736f7d362f4c85644f345f9f07293f85b
- 四模式TSV: e2374923e60041206721d79a682692c514ab400fe07e0ded50390cc1949baf86
- 参数.75研究摘要: 2c082cd1d2df2ca2d07f83ec6fa477b6b3d175e5b239814275c0346eb8f9a083
- 参数1.0研究摘要: 5b5b51ab824a10e0f30940a6dd3d593038bddcfbb3fbc0868149972ad560ad92

结论：作者隔离实验 PASS（仅局部地质参考项可控性及实际定向旧回归），等待独立复测；项目与真实西欧预设保持HOLD，不含游戏发布批准。
