# P0/Q6 独立审查：PASS_ONE_NATIVE_MEASUREMENT / 游戏性能HOLD
单一Gold种子6542668978087074185、reference、I2四块(511/512,−705/−704)，同一Java21进程、一次实际性能测量（没有独立第二轮）。冻结harness SHA8d7e8e90aef60c03d1830c91f82b038d1fd632604cf8d185d6dc6392af370cc4，实际runtime495=489父类逐字节+6 harness，无重复类、均major65；105源、43fixtures SHA锁不变。B2b旧两处固定覆盖不是本轮新改动。作者实际exit0、11276检查，每模式实际1024列；独立对照已有真实I2 readback 1024×24=24576字段精确一致，三路径输出字节SHA2c2a8c1c73d4f82f2fa8f4bbc60125a9457a9f73ed19c539a9c400fb844b4f0a，同模型、身份/坐标、public prior模式、H0/WholeBlocks与UNKNOWN水，没有通过减少地理算法获得速度。

## 真实单轮数据独立重算
|同样1024列|A逐列新Scratch|B每chunk单线程Session|C每chunk原批量samplePriors|
|---|---:|---:|---:|
|总墙钟 ms|2937.871|45.848|34.163|
|主线程CPU ms|2848.112|45.815|34.230|
|主线程累积分配 bytes|753056688|7410536|7426088|
|实际单列 P50 ms|2.157757|0.002824|NA|
|实际单列 P95 ms|6.055490|0.060290|NA|
|实际单列 P99 ms|13.145190|0.337019|NA|
|真实4块墙钟 min..max ms|503.123..1278.612|2.914..18.572|2.604..15.168|
|相对A总墙钟倍率|1|64.078|85.995|

独立按实际每列/块原始TSV重算nearest-rank，确认所有数与作者stdout，2048列计时样本来自A/B各1024，C仅真实批整体，不伪造逐列。总时间为各模式真实有限调用墙钟加总，不包含未计时验证/读文件。B setup合0.669652ms、close合0.004407ms包含在块计时，最后一次创建0.655180ms异常较大，未删除。C source samplePriors返回批次真正原始结果列表，A/B逐列同MacroPrior/H0/WholeBlocks。各模式预创建结果容器/计时数组及最终List.copyOf在墙钟窗口外，故不代表整个请求端到端；A/B逐列nanoTime额外开销，不能把B/C的1.34倍当稳定优势。CPU计数开始略早且结束略晚于wall，C总CPU略大0.067ms不是并行超速，主线程累积分配不是峰值/RSS/保留内存。约99%分配下降属于此窗、此计时区间的实际累计值。

预热每模式32个同样已登记列且排除统计，真正4块顺序ABC/BCA/CAB/ACB；单进程局部预热不保证JIT稳态，A首块1.279s而后约0.503–0.592s，B/C同样波动。n4整块P95/P99按nearest-rank等于样本最大，不能当稳健生产分位。单列1024也不是1024个独立场景/进程。2 activeProcessors、maxHeap768MiB、Java21.0.13.1+2，JFR在测量期间开启；没有强制GC，没有额外轮次。仅支持强方向：减少每列fresh Scratch 重复工作；不支持真实服务器FPS/TPS/MSPT/P99或可玩性能。

## JFR独立实际读取
原recording SHA256 1ec22dbb46c6390ae6227b159cfb09644a9c1bb1d8ca9c9ae00abbf638b5e5f2。JDK原jfr summary/print实读，不启动新recording。12个custom arm/chunk spans完整按预登记顺序、互不重叠，event时长比墙钟区间大22–67µs（计数/封装），108 top groups与作者精确匹配；主线程样本1053（全局 execution117+allocation939，3个非主线程分配样本）。A/B/C主线程execution115/1/0、allocation908/12/10，arm外样本7。8个全局GC，精确总事件时长40.549536ms，作者36ms是逐事件toMillis截断相加，标注近似，非精确差异且非某arm专属。采样事件不是调用次数或精准每栈分配字节，C无execution sample不意味着没有CPU。 
A execution热点assignPlate39/pangaeaCore32/HashMap.getNode10等；allocation热点PlateGeometry.lobe178/FdLibm Sin104/Cos103/ContinentalField.candidates101/Scratch.fine64等。独立复算分组相同。这与真实源码冷反复计算地质结构对应，不必要重复牺牲地理逻辑。

## 现有可直接复用边界与限制
原 TectonicContext.macroHeight(p)调用新Scratch；Session一线程持同一Scratch，active()拒绝外线程与close后访问，close丢弃缓存；MacroGrid4首次查询绑定全WorldKey，拒绝同seed异维度/规则/identity。MacroGrid4 1024 node slots +16 tile slots；fine、continent和motion各1024项清理，漂移bank32 plan/192引用，VolcanicMemo8/8/4等原有约束。不引入新的全局长期缓存或跨线程共享状态。
从已有真实I2 Gold reference每块各64 ALIGNED/LINEAR_X/LINEAR_Z/BILINEAR、无VOLCANO_EXACT；静态依赖地址每chunk576次节点读取，仅81个唯一地址，说明复用机制存在结构性机会。不是实测cache命中率；直接slot冲突、火山exact跳过节点memo、大范围跨chunk、异维度、并发或JIT均会改实际收益。建议电脑最小真实Q6入口：若整chunk已登记完整请求，优先复用原batch samplePriors（固定256绝对列、同owner）；若MC入口要求流式逐列，则各chunk/线程独立Session并finally关闭。B/C实际输出完全相同，C单轮略快不宣称普适最优。保留自然地理源及UNKNOWN水/材料，不向MC虚构BlockState/heightmap或新异步生成路线；先真实API和FULL/存档/实际性能验证。
没有新生产算法、没有MC/JAR运行、未移除核心机制；一轮native证据PASS，真实游戏性能和正式生产继续HOLD。停止写入。
