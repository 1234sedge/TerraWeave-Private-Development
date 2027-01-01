# TerraWeave A′ S2b3c.2.1｜空高度合同验证工具独立复审
**工程健康度同范围阶段估评 85/100、技术债15/100；研究HOLD。原工具P3只部分闭合。生产地理与温压状态本轮完全未改、没有发现新增生产P0/P1/P2。** 原先真实正次正规高度NA导致数值验证器解析失败的问题已修；本轮独立新反例表明，紧邻正规/次正规边界的错误「已发布height」仍能被单独数值验证器通过。这是P3测试工具离散字段合同缺口，须进行最小系统性修正后才可宣称该P3全面关闭；完整冻结入口的真实数据固定SHA及实际Java私构owner门仍有效，未发生真实生产错误/正式发布或存档污染。

## 1. 精确来源、重建及证据链
- 当前冻结ZIP 2,740,404B，466记录/465清单，SHA256 00b09d3252474d6ea6be224c4cfb5e71ad9fdd3233f2c50e95ee1bb8e0c6835e。
- 前版S2b3c.2 2,491,817B，348/347，db763cefae6dd3a971a00d597382124a51fb9a7f1455489039c8e416a174ce1b；前Air 4,649,750B，382/381，ea551f5b925140588828110dec810ab63ba6979916154056e69e686fc4e272b6；P2原红绿探针1,964,006B，15/14，d3e0da87e9a83d61392e19164278fb4c20cb09ba2337f93624fa5109ff6969c9；精确Git bundle 1,060,142B，a5b50c6349fc79c3a281dbc443e6d1cfbff3640c3432bc559803bd08470395cd。四ZIP CRC、安全路径、完整清单实核。
- 整个payload 146文件逐byte与前版一致，含101 Java (36 core/10 research/55 verification)、43 fixture、源锁9ca421c362d6338808a4027f5c2d6d6c0b12893788c51e64c77b7ec4e3ef8e6f。独立从真实源重建全部437 Java21 major65 class，精确匹配旧锁及class见证9be1f69673cd52270f6134c7a301c6d86ce737d90cc6e92bc78ae1d7d4c11213。共同文件除归档清单/索引，只有 verify-dry.py 改变。新Java独立控制仅测试，不属于锁定生产/研究源。原 checker 保存的 verify-dry-before.py 与实际前版逐byte。Git 02d90ae61cdd623514692485db580074fa76ade3、tree e932c7db26ce51b0b96b39c72bf09e2da4955413，174 tracked clean，真实 bundle verify/fsck。未改共同Git、候选或用户正式世界。
- 独立隔离真实执行原 `REPRODUCE-DRY-TOOL.sh`，Java21从源码全编，47组/11静态、实际60子退出58×0、2预期真实类型拒1；28旧地理输出、原P2/P3/Air/Dry实际均通过。原dry两个顺序SHA2a7127af3fbc55d8d6351974d51bcf90f32e00a2169267ec66bf8973ccf9bbc9，43,029 checks/17拒，旧6+3类型负编译。历史257逻辑文件中独立重现256逐byte；唯一 land-threads.stdout 两真实竞争线程胜者交换，但两份都严格FAILED_NO_PUBLISH/VALIDATED_CLOSED、唯一epoch1，不是生成数据变化（保留第一严格比对失败及限于该明确竞态语义的复核，不改原断言）；22 P2原探针100%逐byte。一次云执行器断连；原整入口已走至新mutations首模式15负、第二模式7负以及4正，共26已完成。该进程整入口最终exit未知且未宣称exit0，重连后原实际fresh class、旧新输出及临时输入仍在；对缺失42项逐一以同冻结源/真值续跑，42均真实退出及stdout/stderr与候选冻结原证逐byte。同一矩阵实际68/68 = 60明确拒 + 8正 （普通/-OO/PYTHONOPTIMIZE1/2）。这是独立恢复续跑，不是伪造原整脚本完成。旧/新原工具附加证据实际旧oracle SHA411dca6a9e61e03b0b630e66ae2f3a7fb47fad6b06d47e48b334bf9e536eaeac、新扩展oracle SHA e43e1ee6aea0b9628c61eb9f795c1968f66804b1ae010488b68cffc76455eb97。
- 三真实注册原GOLD完整根输出 SHA02f7e072b58d7af23998bc476edd9631eb93a338110845da28d921fda9a332c5，连接原真实raw的扩展SHA2404cf32fbbb1ec9a2523e3fa64b7875aa66cb2d136a21ee376db83fbc21d5ff，实际旧验证器exit1 ValueError，新四模式通过。原15真实全行突变对应60拒均明确DRY_DECIMAL_REJECT，不以偶然parser异常代替pass。正常记录与原数学标准未放宽。

## 2. 已验证修补有效点、约束与数值权威
`verify-dry.py:77–106` 新空height分支先要求 NUMERIC_UNREPRESENTABLE＋height/T/p均NA。真实sample/head/scale/offset须正常合法（有限正scale/offset皆normal、delta≥MIN_NORMAL、head+delta严格相同、半开垂直界、ULP相对误差1e-9、普通正产品，与请求差1e-9）；Fraction精确二进制差积再证z正、未越11000、真实相对请求误差；普通二步结果必须正次正规。原Air禁止0或下溢至0的签发，新验证同样拒。兼顾旧空surface；实际气象位置、水深、真实温压/湿度、风雨仍UNKNOWN。本轮验证工具只数学，不能充当天气数据。
`verify-dry.py:107–138` 保留旧高精度域/3u表示误差/T≤8u/p≤64u/预登记固定表和不随-O绕过的explicit need; 新发布height须finite normal。原数学结果、旧真实地形、源码/类/fixture完全同；未引入第二套物理建模或新cache。
新增独立 `AdditionalSubnormalControls.java`：从真实冻结根和已有AirReferenceScope生成新的非预登记scale。五个真实datum head63/-41/-1/0/4159，各320输入，合计1600试验/8005检查，连续两次逐byte同。547实证正次正规全部NUMERIC_UNREPRESENTABLE，height/T/p皆NA；1053实证普通正normal高度维持发布真实z，双T/p皆空。没有实际Air输入拒（所有样本均合法），未证“exact normal但普通次正规”另标NOT_WITNESSED。择每个见证datum前8个，32新增真实NA行进入原实际raw的新扩展数值审查，普通/-OO相同pass；真行SHA e771135c47f6ec21a05187abb25dcede12407b011a6ccfb8a267d6f7b16445fc，扩展raw SHA494f7c8a28a779b5a8a06cedba47347fb2c3fc121099dcf8f271651d46084a88。实际额外范围：
| head | 正次正规 | 正normal | 超界/拒 |
|---:|---:|---:|---:|
|63|156|164|0|
|-41|171|149|0|
|-1|68|252|0|
|0|0|320|0|
|4159|152|168|0|
不冒称未见证head0正次正规。

## 3. 新实证P3：最后一个次正规→第一个正规，错误字段发布仍通过
不是实际Java/真实物理错误，是数学验证器没有统一决定height字段是否存在。独立真实 `AdjacentNormalBoundary.java` 测三组真GOLD完整海根、合法场景 offset=Double.MIN_NORMAL：
| head | scale | 真实sampleY | 普通二步z | 真实状态/height |
|--:|---|---|---|---|
|63|0x1.ffffffffffffep-1022|0x1.fcp5|0x0.fffffffffffffp-1022|NUMERIC_UNREPRESENTABLE / NA|
|-41|0x1.ffffffffffffep-1021|-0x1.46p5|0x0.fffffffffffffp-1022|NUMERIC_UNREPRESENTABLE / NA|
|4159|0x1.ffffffffffffep-1020|0x1.03f2p12|0x0.fffffffffffffp-1022|NUMERIC_UNREPRESENTABLE / NA|
与三个同一真实head、正常scale=2/4/8×MIN_NORMAL的对照，真z=MIN_NORMAL，height有值但T/p仍NA，全部Java正逻辑。
- 只将上述三真次正规记录的height替换为MIN_NORMAL，保持其余有效原始字段和显式NUMERIC_UNREPRESENTABLE，产生**测试手工负例**，非真实生成数据；其相对差≈2.0000000000000004u，旧3u误差带允许之。新 `verify-dry.py:109–110` 只验证**声称发布的**值是normal，而没有统一计算实际普通z来判该字段是否可能发布，后面 :115–118 只认温压不可表示，导致伪造height误通过。实际独立普通/-OO均exit0、stdout PASS且stderr空。合成负例扩展表SHA26cb45417631a05ab272ef0fc521aff024b4a42f800e946f5c49de9104935f5a；6真实对照扩展表SHA e39f79e0f5c455b60f33019d0f7030f86e4dc03385de53d609c7f4006848934c。
- **风险界限**：原完整冻结入口先对真实3条独立probe SHA及扩展原实际raw SHA做严格字节锁，与上述手工负例不同，实际Java原正常值仍对，不能将此伪造对照称实际生产污染； standalone checker若未来被用于新任意真实数据，可能在离散状态上“通过不可能的输出”，P3应闭合。它不能把T/p空变真实温压或改变地理结果。
- **最小系统修复**：同一个验证分支先确定来源/positive ordinary coordinate（sample-head）*scale，校验真场景与精确Fractions；在物理误差比较前单独验证离散字段可用性：普通结果非finite、非positive、低于MIN_NORMAL必须不发布height/T/p且按原合同明确拒/未表示；普通结果有限normal时必须发布normal height（即使NOT_REPRESENTABLE温压）；UNRESOLVED则三个字段空。之后才执行原3u表示/T8u/p64u误差比较及精确11000域，不能用误差带补偿**状态/字段存在性**。复用已有同源输入验证，勿重复实现新的地理权威接口；此外独立测试三个实际邻normal以及fake发布height，同时正常MIN_NORMAL空height必须仍拒。初始空height分支修补不再逐个异常字符串打补丁。保持完整Java/source/class SHA。

## 4. 独立其它负例及来源身份边界
`independent_tool_mutations.py` 真调用30次（普通/-OO）→22明确语义拒：负、Inf、NaN尺度/offset、尺度×2/同时offset×2的单位误用、sample零位移、超垂直域、只发布压力、超域错误status、错root、旧FIXED错WorldKey维度。每个错误文本对应明确条件，非解析随机栈。另4个故意改变新增CONTROL的dim、absolute column、epoch=-1、scenario version空字符串，真实standalone numeric checker在两模式数学通过，但完整冻结入口固定three+extended hash与所有实际Java来源认证均阻止这些改变的证据被采用（共8个验证器局限反例）。
这不是新增程序安全缺陷，也不是私构Reference可被伪造；工具当前是对**已实际签发、来源已锁**的原始记录进行数学检查，不可能从TSV字符串还原Java sample object identity。建议明确工具名字/文档和调用契约：所有正式真实控制输入均来自固定注册Java/同版本源+class+输出SHA严格关联，未锁独立控制只可作数学/合成拒绝试验，不发布为实际来源证据。在未来动态数据需要认证时，使用实际现有producer/role/世界及完整revision证明函数的清单，而非在Python重建地理逻辑；本轮已验证冻结入口无该污染。旧FIXED 1492严格对照原revision不改变。既有 runner 裸wait4无局部timeout P3仍继承，云中断本次实际说明独立恢复和保存的重要性，未见真实子进程泄漏，不能因故障假报全部正常。

## 5. 固定工程分和未验门
同原研究范围（非全MC模组）维持85/100，屎山/技术债15/100：架构18/20、可维护性11/15、耦合13/15、数据一致性14/15、规范9/10、测试可靠性9/10、性能资源7/10、技术债4/5。理由：统一入口、100%旧源/真实class/fixture保留；旧真实产物不动，新增数学合同明确，当前P3已部分修但一项新经实际证实的同根离散空值缺口仍需闭合。无新增生产P0/P1/P2，不额外为“改了工具/加了测试”加分或双扣同一P3。原研究与程序整体HOLD，尚无真实气象T/p/q/RH、动态风雨/河流/演化、实际FULL/NBT、性能尾延迟/TPS、真实客户端兼容、正式存档或视觉/生存/图册评分。实测包含有限科学和数据验证，不等实服性能，也未启动游戏。共享主线和历史版本均不动。
