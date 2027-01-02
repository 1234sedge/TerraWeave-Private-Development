# TW-H2｜有限真实来源的精确双录托管事务（独立研究 HOLD）

固定电脑H1归档commit 5e7e7a52ed9a09befdc9917aced881506e857e1c，地理OB4父6618dd4fe242617b7a76853925d4ec779fb42d2c、source-lock b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；设计 phase03-h2-study/design/DESIGN.zh-CN.md SHA a4f479bd8d4f27ce025bbbc1c502771b9e847293ad35ef465e3d8cf5786d714f。手机B2b未启用，不写电脑Q5、生产源码、协议、存档、远端，不再造相变/热力核，无实际降雨、河湖、水头、自然流速或外部出水。

## 来源与一次事务

作者实际从公开GitHub REST递归tree获取准确commit、非truncated；15个H1关键文件从固定commit raw地址读取，逐个核Git blob SHA1、字节数及SHA256（h1-intake/READ-MANIFEST.tsv SHA c10dddaad25c6581c0d9880560692823a54bff56c5e038599072f57b8d1c2076）。根另下载完整45文件在h1-fixed，H1源/门逐位同作者独立读取；固定H1DepositView源SHA86ff8247eccd369a6b46495966a4d214919139fabe8aa765ff73e3264ea56b04，作者门SHA1703d86da56d67d129dea6b5b58ca14365d3120a6a00932d169cda31ebce5cfc。

H1只是已经记账的派生诊断，其Batch/Quantity公开record可造值，绝不作为H2库存/存入权威。H2仅调用H1.bind/describePath获得同一真实H0床面D8路径，不调用H1.evaluate的派生量入库。每次prepare仅创建一个独立反事实Trial，内部一次执行真实OB4 prepare/equilibrate，要求真实OB3、原canonical PilotProfile-v1、1m²/1m/block、固定GOLD两实际列、真实H0来源引用、完整WorldKey/Mapping/Revision、16子步、正确elapsed以及OB4皮肤库存逐位等于OB3，无任意State/Ledger/H1 view/Receipt能够作为提交输入。

Trial私有构造，唯一Permit，单列+显式Scenario+原source/完整revision+实际path，单一current不可变Snapshot，commit及snapshot均synchronized。先判foreign token，随后判本trial已spent。只有一次合法正额同时发布完整借贷；失败/未知/超额无receipt、保持原Snapshot引用且不耗机会。explicit零（含−0）NO_TRANSFER，无receipt/无增加/不消费机会；spent后含0/缺项一律REPLAY_REJECTED。不同trial即使参数相同也不混合、不共享Permit，是不同反事实试验；无全局去重、持续演化、跨进程/持久化/存档保证。

## 数值与边界

binary64原编码以精确new BigDecimal(double)表示，非十进制近似。已混合皮肤总水B来自真实OB4，原canonical水C，实际OB3名义沉积N；可授权量A=min(N,B−C)，不借原水库或多出的rounding余量。正请求E kg要求有限正常double（positive subnormal UNKNOWN_MODEL_LIMIT，非有限/负非法），E≤A且E≤B。唯一试验ledger：
- donor water B'=B−E；E进入原source-column escrow，剩余eligible=A−E；永远B'≥C。
- 只按实际混合皮肤温度T、原液体cp及binary64参考Tref=273.15K：借贷参考sens heat Q=E·cp·(T−Tref)；donor stored reference H'=H−Q，源混合温度/substrate capacity不变，原OB4空气及H0不变。
- 用旧已接受储量H，源计算 residual=H−(Csub+B cp)(T−Tref) 检查原浮点量级，不假装完全物理精确。同温同substrate下事务后热残差精确等于源残差，mass/heat双录残差BigDecimal精确0。不重复记机械输入时较冷空气焓、潜热、压力或位能。既有原OB4空气+皮肤为不可变历史，不可再与本试验ledger累加。
- V=E/ρ，worldV=V/(metresPerBlock)^3（canonical area1/density1000/scale1）；不计算水头或水面。SOURCE_SURFACE_ESCROW只在源列条件信用；OPEN_BOUNDARY_PENDING仅当真实H1 path最后OPEN_BOUNDARY且无receiver，附实际边界末端引用，**credit仍在源列托管**，无物理转移到末端/域外。其他终止返回UNKNOWN_DESTINATION无借贷。实际H0 WaterState始终UNKNOWN无数值head；固定两正热力点尚未观察到自然non-open路径，遵照设计不扩搜/造床面，实际触发该分支UNVERIFIED。

## 实际构建及验收

Temurin Java21.0.13.1+2。原冻结核心105源43fixture456class及OB1–4源码/class/out锁实际核对exit0。H1原jdk.compiler -source21 -target21语义编译原OB1源码8class和固定H1 13class，每个H1 class SHA与5e7e7a52公开原manifest完全一致；OB4唯一已冻结38class（含唯一OB2 overlay，不混旧OB2/3）。组装唯一路径515父runtime、逐class路径hash、无重复类。
新H2仅H2SurfaceEscrow.java、H2SurfaceEscrowGate.java两源，javac --release21实际成功；clean重编13新增class与初编逐位相同，最终独立单classpath528class中515/515父类原字节不变，无旧类覆盖。

实际唯一runtime四模式 -ea/-da × forward/reverse 全部exit0、stdout逐位一致SHA fba99098fa149c2943c1836b8bbf3c6427189dc98d75426b13163d392bd1c644。每模式747检查、11正额一次commit、14 UNKNOWN、6显式零NO_TRANSFER、32拒绝（超额、foreign owner/seed/epoch、非法输入等）、13重放拒。8线程同permit抢占实际1成功7拒，128次并发snapshot每次完整旧态或新态，不能只看到单边credit；相同Scenario两独立试验互用Permit拒，失败后合法同trial仍可提交。

实际Q10MJ/m²、原OB3机械.125kg/m²的两实际GOLD 5×5试点，E=.0625kg：

| 真实列 | 原canonical水 kg | 已混合 donor kg | 借贷参考 sensible J | donor余 kg | 实际边界 |
|---|---:|---:|---:|---:|---|
| HIGH (20864,−9600) | 0 | .125 | 6201.5692017595038976… | .0625 | 三步，末端(20866,−9602) |
| LOW (21888,−9600) | 999.136000000000422… | 999.261000000000422… | 4573.0848017712558118… | 999.198500000000422… | 三步，末端(21886,−9602) |

两者各credit .0625kg=0.0000625m³/世界³，实际H0水仍UNKNOWN。不同于原机械沉积时空气温度焓约469/1121J；混合皮肤出账须借当前混合相sens热。1×1真实开放边界只记录原列待确认terminal，未虚构域外移出。合法OB1父显式边界scenario+OB2/3/4亦接受正额托管，不宣自然流/雨。seed42独立真实几何样点可读，热力源拒绝，故无H2库存凭证。

真实湿tank浮点对抗：LOW原 .3 kg名义，实际B−C=.299999999999954525264911…，名义double .2999999999999999889…拒绝；实际精确可表示max接受后恰回canonical原水。LOW .1名义反向小于实际增量，Math.nextUp(.1)拒，恰好.1合法，不花rounding余量；LOW 1e−5原机械真实接受但增量较小，名义拒绝，实际max可接受。MIN_VALUE正subnormal拒；MIN_NORMAL在精确十进制条件ledger中可计算且借贷不消失，不宣物理有效精度。零、未知冷却/转移、过量父请求、暖域外、foreign WorldKey/epoch/column/grid、null/非法金额均真实负例。

## 原依赖回归、回滚

固定H1作者4模式真实重跑，每模式13,428检查/20拒，与5e7e7a52历史stdout SHA699f277cbd2f71d5a77bbede8610cbe70e363b065a5b74d629c7c93758594384逐位一致；原OB3正向gate1497检查/34接受/30unknown/11拒，stdout4d463f7e5d9334438b3cb75aa3d8ff4c83af73d215e38a01a0b2c37a679294cb；原OB4正向gate943/30接受/15unknown/9invalid，stdout3e9bb6d3cbf712135f135d989c238cb29bffe60d08869062d70dcbbdfdacd6da，均exit0。最初OB4比较文件名误写致cmp exit2保留说明，JVM已实际exit0；改用真实原ea-forward.stdout比较exit0，无重复运行或改变门。原父105/43/456、OB1–4锁、H1两Java、515父类前后实际SHA重新核对exit0。本轮不重复完整47+28（生产算法无变化），游戏/FULL/NBT/存档/性能/自然水流或外部边界的物理验收保持UNVERIFIED。

REPLAY-H2.sh 从归档根的原锁源码、新独立输出进行core/OB1/OB4/H1再编译、父class set精确检查、H2 clean编译与最终唯一runtime、4模式新旧实际运行及OB3/4正向；脚本bash语法检查通过，对应实际子步骤已执行或使用真实冻结父字节（未为形式再跑整个wrapper）。回滚直接不引用新增H2类；试验无磁盘/游戏库存写入。原H1路径未改。

最终SHA256：
- H2SurfaceEscrow.java 1f1f97c4eb599527cfe558dab8251ff4f4e0bf308f54a60a592d75bba47b4b11
- H2SurfaceEscrowGate.java 361b0975158189d2f0b0359ab5e4f7895252b08567f3112910db5290d20eebe0
- 新13类清单 69cade7216a07d9b7e86033906d2f6c3dbe8cd773470a2a7e1e56b19c7d1bbc3
- 515父类清单 6ebd414ba69d1bab9bd5050893bc960c257aeba556455f2e16de39489f8ef38b
- 528唯一runtime清单 bf4c60d59d5890c4709ada52d6d83a4a22df60c880cb092fced93b3c1530c62b
- 4模式stdout fba99098fa149c2943c1836b8bbf3c6427189dc98d75426b13163d392bd1c644
- REPLAY-H2.sh 189f5ecd782295dc799b7f93993490fb11b3c3e7ce8961f5d115fe48c25341c6

作者PASS仅有限条件skin-to-source escrow一次精确账，未证明实际地表水库存、可持续流域或实际开放边界。两源已冻结并停止写入，独审及负责人批准之前不整合。
