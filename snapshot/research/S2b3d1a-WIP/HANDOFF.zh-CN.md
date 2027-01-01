# TerraWeave A′ S2b3c.3 / S2b3d.1a｜同源日均大气顶太阳强迫
## 电脑Dot停写交接：未完成验收（HOLD/WIP）

项目负责人要求结束电脑端今日研发，本切片冻结停写，不再启动新测试或编译。所有实际命令已退出；无挂起Java生产者。没有Git commit、merge、push、协议变化、游戏存档或正式mod变更；此包不是安装包，也不表示阶段验收通过。下一唯一写者需遵循项目总纲及协作权属，不直接修改共同main。

### 1. 精确基线与唯一源码改动
- 基线S2b3c.2.2原冻结ZIP 3,084,479B SHA256 2d62f884ad7504acdf843215c5997038bcb3e812eecd3768c4f3926ef48c323a；原101 Java、43fixture、437classes，原源锁9ca421c362d6338808a4027f5c2d6d6c0b12893788c51e64c77b7ec4e3ef8e6f、真class见证9be1f69673cd52270f6134c7a301c6d86ce737d90cc6e92bc78ae1d7d4c11213。完整旧ZIP及真实验证器/旧入口独立保留。
- 原完整本地Git bundle SHA a5b50c6349fc79c3a281dbc443e6d1cfbff3640c3432bc559803bd08470395cd，固定02d90ae61cdd623514692485db580074fa76ade3。历史数据依精确原件，不使用旧类作为当前编译输入。
- 独立地理论证ZIP SHA a6ccb370db593d768b064eb0640357a33cc90ac021b5c662b7f5c2592182192a，solar-design/内含全部原设计文件与预注册对照表。此切片仅D1，不做后续37个局地H0叶、当地热平衡、气压边界/相变/雨。
- 唯一冻结旧源码变化 candidate/payload/src/core/tw/core/ZonalForcing.java，旧09826d0d8c54d8d53e134ec2d61f28544589018ed44c3f4ddd71105765bd5bb6，新34d67899700ddaf22a04463aaad5d587af83e2e76f4f44089f86f2bbf6ba67a9。只增加原qDay的私有24×257存储及同源模型查询/内部标量读取，旧qDay公式、sumQ/sumQ1及旧EBM未改。公开 dailyMeanToaWm2AtModelZ(seed,zModel,localSlot)，已有经纬度/同interpLut，内部标量接口不暴露数组。新增唯一锁定验证源SolarForcingActualGate.java SHA e830df128635d5bddc564e74f68b79abd3870e0780e8de759ea96add337b42aa。
- 102 Java（36 core/10 research/56 verification）、43旧fixture、439实际fresh compiled class。新source-lock 0c6159c562bd2290db68b9c39130321e46af4c241933ac72d9faa953017c5fb2，真class witness 1c75eff7b476d17c608f3794c8c8a5bc1ca5e489b82828a40cbc95c6c7ace945。原435类逐字不变，ZonalForcing.class及其LatitudeBackground nested为唯一旧类变化；两新类SolarForcingActualGate及Point。不能宣称旧437类全同；后续需正式ABI/去LineNumberTable审查。
- candidate/是完整可恢复当前WIP，原工具、fixtures、参考表均保留；原旧脚本仅历史用途，不可误作为新lock直接入口。stage-toa-lock.py真实fresh compile witness生成器是从旧锁开始的一次性迁移（现新锁已生成，勿直接重跑在冻结候选上）。

### 2. 实际已完成（不等于整轮验收）
- 精确原.2.2完整旧源码独立重建，真实旧47全过；437class原见证exact，122.337s，361812KiB，退出0。最初缺/usr/bin/time启动错误127亦保留，其后Python subprocess/rusage真重跑。old47/gate-logs为全部旧实际门日志；无class二进制或游戏存档。
- 原未提供独立物理TOA读入口的实际编译负例BeforeApiRed.java在旧类失败（不是旧EBM缺陷），新编译通过。两组相同LegacyZonalReplay test分别编译和真实执行，99,418旧公开及包内函数输出同位摘要 af9cacbf10298ff93f351cf72e36a3543e9cd58310b384b13d8cb665d0e9da23；输出SHA63745021906ed343b2e69eb3ae9c5da74bbda8e176d7cf8be982fca220763b22。原冻结649bits仍需新完整门复跑，不用此新摘要替代。
- 新候选fresh compile 36 core、仅以新core classpath编66 research/verification成功，439class见证。新定向实际TOA退出0、3.445s/155936KiB，stdout SHA 0ec7bc08a1555cec83f7aa97989984bc6d47fad1f9a99a69abe31b124fb518f7。4,751,035检查、18非法输入拒；6168原节点、1,572,888细纬度查值（原区间256分），节点历史原值与新值按公开非负合同，独立解析和每日65,536点积分；真实33风父+17根纬度×24=1200旧实际坐标；正逆序、840跨seed/坐标向量双线程一致、折叠极地同local slot无断崖。真实qDay slot18/pole=−0x1.a1e9ac464d9f3p-46（约−2.32e−14W/m²），新查询+0，旧EBM原输入不变。508节点严格夜间零；1448细网极夜侧插值非零（明示量化误差）。实测细网最大0x1.24c5569213eabp-4≈0.071478W/m²；实测格斜率0x1.543f7413fbb12p9，Lipschitz半细格余量0x1.604b2f5afbd3cp-6，合计<预注册0.10W/m²。不是地面净能量/温压、全球日历或真实气象。
- **尚未**：新完整research_entry 47/portable11；2.2 P2/P3/Air/Dry全部集成；28地理输出、旧649原bits、原P2 22探针的候选全复跑；独立Python物理/预注册表对照验收、class正式ABI对照与独立Agent审查。无新增正式工程分数，无安装包。真实当地表面、温压、水汽、湿度、雨均UNKNOWN，当前仅日均大气顶短波模型输入W/m²。

### 3. 下一Agent接续顺序（不要另造公式或把未完成当验收）
1. 恢复精确上下游冻结件；从当前WIP完整源码复制新的独占工作副本，验证SHA256SUMS和原/新源锁、CLASS-TOA-TRANSITION.tsv、候选439见证。原candidate/payload/research_entry.py未变。执行 python -B <copy>/payload/research_entry.py verify --payload <copy>/payload；新实际 build --payload <copy>/payload --out <新空目录> --gates，核新439见证；原EXACT-PRIOR-GEOGRAPHY.sha256原28项比较。使用原02d90ae bundle的portable-static-negative-test.py真实旧11门，不放宽。
2. 原REPRODUCE-DRY-UNIFIED.sh、REPRODUCE-DRY-REGISTERED-BASE.sh仅能在精确冻结.2.2旧源码真运行；禁止只替换旧哈希冒称旧验收不变。建立当前明确有意单源过渡的独立复现入口，复用旧2.2全部门。旧P2红必须用真正冻结.2.2 ZonalForcing旧源09826...及warm-before/WarmSaturationCapacity.java独立编旧类，verify-p2-old-classes.py原样核旧；新P2必须用当前新clean类。旧99src/433classes确认在旧源码/真实旧类保持，当前仅允许1个Zonal源、2指定类变化，其他不变。原overlay、649bits、P2 22、a38/fdd实际、Air f27、Dry2a7127、原 oracle、2.2四模式均需真实候选重执行一致。
3. 核旧可访问ABI和新ABI，原所有签名不变；新公开只有TOA查值、包内同权威标量。旧LatitudeBackground nested javap -v去LineNumberTable及路径/校验metadata逐结构比较，同时其他435原类逐byte。正式diff排除原公式/累加顺序变化。新clean再次执行LegacyZonalReplay原旧新双侧位对照。
4. 当前SolarForcingActualGate在新clean classpath重新运行：java -XX:ActiveProcessorCount=2 -XX:-UsePerfData -Xmx512m -Dfile.encoding=UTF-8 -cp <new-clean>/classes tw.core.SolarForcingActualGate <copy>/reference/wind.tsv <copy>/reference/root.tsv。确认完整真stdout同0ec7bc...，原6168节点/细纬度误差，固定1200真点独立对照solar-design/expectations/legacy-grid-33-parent-24-phase-expected.tsv、legacy-grid-root-17-z-24-phase-expected.tsv；实现自测不能代替独立物理oracle。先验0.10不放宽，极夜插值保持合同，不加入另一太阳/气候权威或假温压、水、雨。
5. 完整运行、旧输出保持、独立审查后才正式阶段交付、评分及后续局地37叶设计。当前无真实Minecraft运行、终端视觉或当地热平衡。保全原件、精确证据与回滚，不覆盖main/正式存档。

### 4. 包内恢复索引
candidate/为完整当前WIP；old-logs/、old47/、candidate-witness/和solar-initial/只保真实实际日志/资源和类见证（无class/缓存/存档）；ZonalForcing.diff为唯一旧生产源变化证明。全包成员SHA在SHA256SUMS。原.2.2完整原件独立可恢复。
私有Git只读增量交接只覆盖精确原.2.2上的允许变更Zonal与新增门、源锁及配置/控制；内部恢复包不可当共享源码。状态HOLD_WIP_TRANSFERRED，电脑端源码写者明确停写，未完成的真门交下一位。
