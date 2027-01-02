# H4a 有量纲地表径流输入资格与精确单月算术（R1，HOLD）
无真实自然供给数据的前置研究。当前没有经过授权、下载、固定SHA并验证实际时空网格映射的ERA5-Land数值，所有本次数值均CONTROLLED_ARITHMETIC。实际径流仍SOURCE_NOT_MAPPED/UNKNOWN。未得到地理降水、物理时间或世界物理标尺授权，不生成实际水、库存、水头、天然河流、气候、传给H3的真实供给或Minecraft生产结果。只写新隔离目录，不动父源/远端/存档。

## 数据资格与量纲
设计审计官方ECMWF ERA5-Land documentation：monthly averaged (stream=moda, mean of daily accumulations) hydrological accumulated fields 为m水当量/day。只 surface runoff (sro, param8) 直接符合本试验字段；total runoff包含surface+subsurface，subsurface(param9)、总径流(param205)、P、ET及snowmelt不可塞入该接口。已经由陆面模型分配的径流并非降水原始输入，不能再扣蒸发、降水或二次加地下/总径流。小时累积/mean by hour/月总积累不是MODA每日平均，不能混用；月总通过实际公历日数乘，不乘86400，不固定30天，不假定抽象Minecraft tick等于物理日。权威文档入口 https://confluence.ecmwf.int/spaces/CKB/pages/140385202/ERA5-Land%2Bdata%2Bdocumentation 。实际外部数据若后续获授权也必须同时保留来源/许可、原始SHA、param/stream/单位、Gregorian时段、网格/坐标、投影及原尺度映射权威。
- r = 显式指定非负精确十进制日平均深度 (m水当量/day)。
- d = Gregorian YearMonth.lengthOfMonth()，验证28/29/30/31；年份限定1..9999。
- s = 明确条件假设1m/block或22m/block，不隐含默认、不宣任一为真实TW标尺。单元 p1，A=s² m²。若额外声明面积必须精确等于A。
- 月depth=r*d m，物理m³ V=r*d*A。
- world³ 按精确有理数 V/s³ 表示，不做22m循环小数舍入。H3 resolution 1/256 world³ 意味 qPhysical=s³/256 m³，可用有限十进制精确计算（1m为0.00390625 m³；22m为41.59375 m³）。
- 各列独立 floor(V/qPhysical) potentialWholeQuanta，V=potential*qPhysical+remainderM3 且0≤remainder<qPhysical。世界体积分数精确为remainderM3/s³，同列余量不得丢弃/隐式舍入、不跨列合并多发1量子，不进入H3或任何长期库存。所有列潜在量子的合计用Math.addExact，整笔不完整/超signed-long时无局部数字。
Scope绑定真实H0所有者/完整CandidateRevision及p1足迹，Scenario明确月/scale/mode，Row逐列包含完整revision/month/mode/dataset/variable/aggregation/unit及Optional exact BigDecimal。负数、错误/缺失字段、超预算十进制（precision≤64，绝对scale≤64，非物理上限）、错period/owner/grid、重复/遗漏/外部未知、错误单位和面积拒绝；缺项先验证全部identity再返回UNKNOWN，拒绝冒充0或partial arithmetic。SOURCE_NOT_MAPPED没有数值，EXTERNAL_REVIEWED未获真实映射一律拒绝。同月同输入重放只再次计算诊断，不创立真实/持久幂等性；不同月份没有实际时间推进。
若未来独立授权真实供给，映射H3的localLoss只能依据另有独立的后续路径损耗证据，绝不将ET二次扣除；这里没有H3 Supply或route，无本地损失字段，也不主张实际损失0。

## 真正运行的控制算例
固定双seed各2×2真实H0足迹 Gold(20864,-9600)与42(-9297,-6114)，8个实际注册p1列，H0实际水始终UNKNOWN。条件1m/22m，1月31、2025二月28、2024闰年二月29、4月30日，非实际ER数据，各列0、1e−64、0.0012345、0.0001不同控制输入。不低于分辨率硬凑量子。两seed额外各独立 nearLong.MAX 单列数值场景，合法接受总Long.MAX−1，单列及总量overflow分别拒绝。作者独立由整数比例floor(256*r*d/s)复验商，精确m³与单位量子余量复验闭合。
18单月控制场景72 rows；380 check、83非法拒绝、4 UNKNOWN、4 overflow无结果。四真实执行模式ea/da × forward/reverse 各exit0，canonical两TSV及stdout逐字节一致。这是给出的数学输入，不代表ERA5自然值/真实TW物理体积。
另有root批准的私有test-only两月算术复证（不是新增公开API、自动carry、真实H3账）16行：2024-02 29 days与2024-03 31 days，同owner/revision/grid/scale/模式与连续月份，逐列两月独立m³、余量、潜在extra quanta、余量世界³分母：
- s=1，r=.0001 m/day，0.0029+0.0031m³，每月独立潜在q=0，两余量数学合成潜在1q(0.00390625m³)+0.00209375m³，分母1。
- s=22，r=.002 m/day，28.072+30.008m³，每月q=0，两余量数学合成潜在1q(41.59375m³)+16.48625m³，分母10648。
独立每列前后整量子+物理余量精确相等。同月重复、倒序、间断、不一致scale、跨scope均拒绝pair演示。仅说明未来若处理连续区间必须保留余数的必要性。输出TEST_ONLY_NO_CARRY_ISSUED，实际跨期提交/持久账/路由仍HOLD。

## R1证据修复（非算法变更）
独审发现初版作者gate正常4月与nearLong测试报告 scenario id 重名（每seed旧8行同名）。旧gate、旧真实4模式/TSV保留在rejected-report-id-v1，初版数字正确但追溯标签有歧义。只修作者gate：ID加seed/mode，upper-limit单独命名，双月两个独立试验ID逐行写入。实际Python核report-identity-check.stdout：18个单月ID各4行，8个双月试验ID各4行，二者无重名；旧新数值和除ID外所有字段逐项相同。核心源码SHA未变，R1四模式重新通过。报告ID唯一不代表真实账务幂等或防重复入账。

## 文件、命令、身份
父H5 runtime472固定清单 bd7bc4a490e7b4ed2f7c0dcdc8c7f840d0e60211297242985a61f3e58ba6c647。javac --release 21 -cp H5 unique runtime -d <new-class> src/tw/experiment/H4aMonthlyRunoffArithmetic.java 及gate编译 exit0。新16类与原472类集合无重叠，原类逐字节，合并唯一488。
java -ea/-da -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp <unique-runtime> tw.experiment.H4aMonthlyRunoffActualGate forward/reverse <new-output> 四次实际exit0，实际日志/sha证明。既有源码 verify-parent.py exit0，原105源43fixture456class及OB1–4旧锁。无旧全门再跑，无新性能/实机测量。
完整H5+H4a源包根目录 Java21 REPLAY-H4A.sh 能重新从原pilot-root/payload、原H3两源、H5一源、H4a两源编译，核唯一runtime，再四模式逐位比较；脚本bash -n通过，未额外执行完整旧源码重编复现（本轮已实际使用精确冻结父472 class并新编二源、四模式）。
- core H4aMonthlyRunoffArithmetic.java fc8d178aec5cd1041b9c564524728a7965fc0c4d929a27ee9a97a47849a5e3f1
- gate H4aMonthlyRunoffActualGate.java 962be1f7da73db1240cb50d60705eba22cd57e9004f64f322afcb0c358e9cbe7
- runtime.sha256 488行 c1599e8edb239ae41ba7fcc2b884efbe50a479b759dabff3383655b4ff05957d
- REPLAY-H4A.sh 4d08e0f6ad789a41411c7ec92b5f6558216a65d00b3e46bfc0aec40f91cab91e
- final/ea-forward/controlled-arithmetic.tsv a635f9ee3841dde84a0a62b29b9cc8778ae04e525617e12887ead278d9b7e806
- final/ea-forward/two-month-witness.tsv 1875153c07de1b8c04b88060a46e7f054ae11301e0972238fc07ecd5ec64e964
- final/four-mode-sha256.tsv 1203f4ede46f1dc558d58faad4323c3e3370e1df2d9894340e349bf6a7bc2044。四模式stdout SHA03a7448e527e19f332a823b9d449a7efef13a72cce0b3263ac506b7c80075010。
只归档单份canonical TSV、final中的实际日志/sha、源及复现入口；初版 rejected-report-id-v1 仅保留原gate、canonical拒绝报告及原stdout/err/exit/runtime.sha256（重复实际四模式留本地和SHA，不打包class/巨型目录）。源、父包与共享存档无修改，回滚不采用H4a即可。真实自然供给与完整时空/物理尺度映射仍HOLD/NOT-INSTALL。
