# H7 独立强复测：已有D8对角的两个局部四向中间格几何
**PASS_LOCAL_GEOMETRY_ONLY；实际水、三维方块面可通行、全局D4、自然水文、游戏集成 HOLD。**

## 1. 真实来源、最小改动
冻结单一诊断源码 H7FacePathActualGate.java SHA256 a41c5b9ca8a34220477cd3aa358733e3507943442163ec9676fa2163a536ff0a；原H6 2seed32×32 exact TSV SHA1372d5115a48c9c0c6ed9a04775a7608f2a294d6d2d6d339999d14cffc3ec7c4；独立H6真全域源表 SHA909b01d0003c292cf94f6154fdb86fc9cf3acd2f99744f3ae814cd8eea0839b4。原冻结105源码、43 fixture、456原class锁逐条SHA完全一致，H6 parent 495类原样；H7独编5新增class与作者逐字节相同，无重复FQCN，独立runtime500。零生产算法、新全局水文、路由选择、权威写入。
H7实际逐个私有H6 FOUR_CHUNKS owner重新采集并拼合，一次原SurfaceDrainage，两个历史布局完整结果的身份、profile、epoch、macroY/mode、H0、D8节点、receiver/rank/escape逐项比对。候选源只读诊断；对于每个已有D8对角边(Sx,Sz)→(Tx,Tz)，两候选正交中间格 Mx=(Tx,Sz)、Mz=(Sx,Tz)。实际合法scope内源样本对象bed引用与结果同一，无外部任意bed输入为真实路径。私有诊断通过原SurfaceContract.discretize核身份与I2连续/whole候选数据；连续S≥M≥T、整数firstFree=ceil(H0)分别判断。严格双腿、含平阶、中间高于源、中间低于目标、目标高于源、缺床、无solid、无有效自由索引各自明确。无epsilon，不替换原D8或改变地形。可用候选整格最高solid=firstFree−1；firstFree=maxExclusive没有域内可用自由体素，虽连续床面已知但整格判据必须未知/不可判定；min床为空solid，缺datum未观测。真实数据都在映射范围内（未触边sentinel），所以ceil弱单调不消失的实际门成立；不能无条件推广到sentinel。原WaterCandidate均UNKNOWN、无head，不能把候选firstFree称实际空气。
## 2. 严格实测
双seed各1024真实H0，共2048唯一列。独立先对冻结的真实全域表使用Fraction与数学ceil重算1354个实际对角边、2708个中间格候选；源/目标/两中间H0精确数，不使用作者分类值。作者后冻结候选独编4种ea/da正逆序，每模式40342断言、7异常拒绝，3输出TSV逐位一致：
- paths.tsv SHA8cdca23cc030b0ca9c216eabf2c5b44b01d201bad7638a703dd4cfa54ae930b4；每模式2708行×14独立字段=37912。
- edges.tsv SHA184e696402d65ab4b6159f60ba10d52ee5e68782b0605d6297c41d54bff4e7c9；1354行×10独立字段=13540。
- controlled.tsv SHAcaa97243b357a31c82b1d939fa0af5fedcde13019e5e2a94e0fe06b5e06b9717；10合成case×6独立数字/分类字段=60。均隔离标CONTROLLED_ONLY_NO_ACTUAL_H0。另独立原SurfaceContract受控17例，ea/da各49断言7非法拒绝（负值、±0、极小正值、整数/ULP、缺datum、min空solid、max exclusive sentinel、错epoch/坐标），精确BigDecimal CEILING与原结果一致；不冒充实际H0。附证据表SHA4aaf2d622be092dd53f9934edca7018c99b2b539c9cad6273030054d2a4df55f。
额外将冻结H6输入拷贝后仅追加LF，实际候选进程exit1且未创建输出目录，拒绝SHA错配（原错例可复现：复制原fixture，再printf LF；证据哈希及stderr/exit保留，未归档巨大重复篡改fixture）。实际无未知/空solid/sentinel中间格，对照负例仅合成。实际无中间低于目标者：真正D8最大斜率DOWNHILL如相邻cardinal中间更低于目标，其cardinal斜率本应更大；不应为制造正/反例伪造真实D8。实际无双整数阻障反例。已有控制覆盖单路障碍、平阶、逆目标、缺床等；并非新世界物理验证。
## 3. 真实结果，条件明确
|Seed|对角边|至少一条连续严格|至少一条整数严格|整数仅平阶非增|连续两路被阻但整数可|连续双路非增|整数双路非增|
|---|---:|---:|---:|---:|---:|---:|---:|
|Gold|900|900|409|491|0|900|900|
|42|454|452|158|296|2|430|448|
Gold连续1800条都严格双腿，整数813严格/987含平阶。42连续908候选882严格/26中间更高；整数293严格/609含平阶/6中间更高。整数源目标同层Gold109边、42 4边。跨原四tile边Gold59、42 22个对角边；该路径仅局部几何，不是共享面水量结算。
真实重要反例 42(-9290,-6113)→(-9291,-6114)：连续 S145.16276034442447、Mx145.66628947680707、Mz145.55640238295803、T143.7386407852006，两个M均高于S，连续单调两路线均失败；ceil 146/146/146/144，两整数候选都能以平阶到下降。另一真实42(-9298,-6110)→(-9297,-6111)：连续十六进制 S0x1.0d70185e688fbp7、Mx0x1.0dc2e22fc0fc7p7、Mz0x1.0dbf588192d92p7、T0x1.0d50e03c782e7p7，两个M更高而四整格firstFree均135，全为平阶。这是离散化掩盖连续障碍的真实证据，不是实际分明水通过或“自然出水”成功。反之两局部受阻也不证明不存在其他绕路、加水头溢流或全局连通，禁止把它当作全球无路径。
## 4. 尚待验证
通过仅证明两个正交中间格上候选床面/整数firstFree非增序列。下降腿仍隐含未验证竖向三维通行，整格床面也不是Minecraft实际BlockState、真实空隙、水面、洞穴、实体物理或可通流权威。无实际水、流量、流速、降水、库存、自然出口、Minecraft FULL或发布；未进行新的性能测量。建议在实际Q6接入时仅作为D8几何证据和识别离散障碍的警示，不应为此先增加全局D4/水动力模型或更改真实地形。
独立oracle源表SHA7251966ebb78de0b44e2bbffe0ac96ee06be7cb523e5f3cf0445443a63982dc5；四模式实际stdout SHA37914db0ab2a7531da96de2ddb7564592bdb2f8634e75ddb5585fc5cac465fd0。保留独立复现工具、完整退出码、必要原日志/表；候选三输出由作者已保存，独立byte-identical重放不重复归档。无生产/远程改动。
