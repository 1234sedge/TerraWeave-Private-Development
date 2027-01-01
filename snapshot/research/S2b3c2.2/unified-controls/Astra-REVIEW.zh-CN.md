# TerraWeave A′ S2b3c.2.1 P3验证器独立二审：未关闭
冻结新包 [PRIVATE_ARCHIVE_REFERENCE_USE_SHA256] SHA256 00b09d3252474d6ea6be224c4cfb5e71ad9fdd3233f2c50e95ee1bb8e0c6835e；前包 [PRIVATE_ARCHIVE_REFERENCE_USE_SHA256] SHA db763cefae6dd3a971a00d597382124a51fb9a7f1455489039c8e416a174ce1b。
本次只审验证器，无生产代码、更改候选、Git、Codex、Minecraft操作。清洁编译101 Java+43 fixtures，437类见证SHA 9be1f69673cd52270f6134c7a301c6d86ce737d90cc6e92bc78ae1d7d4c11213，原新source-lock相同（101源、43fixture逐byte、437class锁、实际新编译匹配）。不重复原47全门以免浪费资源。旧真实固定输出从已锁旧ZIP得到。
## 原已修复能力确实通过
隔离实际重编译并运行冻结三真根探针，三个真实header63/-41/4159（同原GOLD完整289根），输出SHA 02f7e072b58d7af23998bc476edd9631eb93a338110845da28d921fda9a332c5。原三真实正次正规普通产品/height、T、p全NA行为正确。新验证器在普通、-OO、PYTHONOPTIMIZE=1/2模式通过旧和扩展两表；15个完整原始记录突变×4=60全部明确DRY_DECIMAL_REJECT，不以parser crash冒充通过；原oracle 411dca6a9e61e03b0b630e66ae2f3a7fb47fad6b06d47e48b334bf9e536eaeac，扩展 e43e1ee6aea0b9628c61eb9f795c1968f66804b1ae010488b68cffc76455eb97。修复的这部分必须保留。原历史旧验证器ValueError红证据已在冻结包；本审尝试独立再现旧红时云断线，未冒称该重复运行完成。
## 新P3-1：非空高度分支允许伪造紧邻正常值
同原真实GOLD根/真实同scope，scale=0x1.ffffffffffffep-1022、请求offset=Double.MIN_NORMAL、head=63、Y=63.5；实际精确二进制差乘=(63.5−63)*scale=MIN_NORMAL−最小正次正规；普通产品z=0x0.fffffffffffffp-1022。实际Java保护正确，返回NUMERIC_UNREPRESENTABLE与height/T/p全NA，真实单CONTROL SHA d90e372d08f33bb0a4c9895176d463709fb5c4ec318065407079069dcc75ffa9。基线完整原表+真实行在-OO通过，SHA ef090d512c7dc1d6aad2001fdf662bd055a696ef1b30ae744e630ba6b57d0e34。
仅伪造r[24]高度为MIN_NORMAL(0x1.0000000000000p-1022)，状态和温压仍保持数值不可表示/NA，真实源坐标、场景均不改：-OO实际exit0/DECIMAL100_PASS（完整表SHA 789ec57472b8a5db279b4a9c62e5b874b2fe9eb184060d8c2eea08f828a6d988）。以独立命名的完整表同一突变，在normal/-OO/env1/env2四模式均错误PASS。其相对误差=2.0000000000000004u，落在现有3u误差门，且T/p确实舍入基准，验证器非空分支未核普通正次正规产品对应高度必须空。
最小修复：共同校验真实Air发行条件（实际坐标/offset/scale/差乘/ULP/相对返回）、先依普通二进制乘积判地理是否可发布，再核状态与optional形态；有限正次正规产品只接受NUMERIC_UNREPRESENTABLE+三NA，不允许伪造普通正常甚至容差内高度；正常产品则不得height NA，精确11km域门和3u数值门不变；正常极小梯度只允许height正常且T,p空。不要将工程误差门用来放松证明状态。Java本身无需修改。
## 新P3-2：附加CONTROL验证数据来源不完整
将同一真实扩展行仅r[2] WorldKey.identity替为wrong-world-identity，仍-OO实际exit0/DECIMAL100_PASS（完整表SHA 455299d6adad61ce664bef3084f218fb87865df339fdb3d7ffdf9e5f6fbda2af）。独立命名突变四模式全部错PASS；仅换seed=42在-OO亦错PASS。原15项wrong-root只校r[18]的字符串根编号；对附加CONTROL/SWEEP缺完整WorldKey、profile、mapping revision、epoch、绝对列及场景约束，不能单据root字符串证明真实来源。
当前冻结CONTROL/SWEEP共4646，均原GOLD world/revision、root中心绝对(21760,-9472)、AUTHENTIC_ROOT_CENTER、epoch0；允许既有实际profile移datum，min/max/sea=(-64,320,63)+shift，原mapping160/64/upper304+shift。对附加实际探针其scope和Scenario必须由独立登记的真实探针身份/合同验证，拒无证世界、seed、错列和版本/epoch，不猜地理来源；无需预先引入新数据系统或重新计算世界。已冻结原入口另有原证据SHA，这防已知文件变更；本问题是独立验证器对物理/来源合法性的误判，非真实Java生成行为缺陷，P3而非P0/P1。
## 实际额外测试分界
额外独立测试在云断线前明确完成17次：4模式真实行PASS，4模式伪正常height错误PASS，4模式错WorldKey.identity错误PASS，-OO错seed错误PASS，-OO伪0高度/错status/伪T/伪actual T四项明确REJECT。没有已完成测试借parser crash。计划更多变体在云连接失败时中断，不列实际完成。重连后原临时证据可恢复。原17实际日志及输入哈希、oracle输出均随附；额外脚本尚含后来计划用例，不能把脚本中列出的全部用例计为已运行。
## 工程结论
前Java源码和范围不变，真实产物没有退化；已知P3修复只关闭原验证器对基本三真次正规的假阴性，却新发现两个同边界/来源审查的假阳性。不能关闭P3。专项保守工程评分94/100上限；较前94.5不抬，测试可靠性扣0.5（架构19、维14.5、耦14.5、数据15、规范9.5、测试9、资源8、债4.5）。开发者原60成功不推翻本审假绿。仍研究HOLD；无新增P0-P2、无真实天气/水文/FULL/视觉/游戏成果。
## 复现
REPRODUCE-CRITICAL.sh <冻结新ZIP> <前版ZIP> <新空目录>，独立只读冻结包和本包probe，实际编译101源不跑旧47、生成三真实行及紧邻MIN_NORMAL新真例，并以完整旧实表生成同一2个关键假绿；四模式复核见已附日志，也可运行原候选自带verify-tool-mutations.py真实60。extra/verify-astra-mutations.py是额外四模式/计划扩展脚本；已完成部分以extra/astra-mutation-summary.log为唯一实际计数。精确输入、输出hash可独立再算。无候选生产源码或游戏JAR。
