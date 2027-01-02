# M1独立审查：PASS_READ_ONLY_AUTHORITY_AUDIT / HOLD_NO_MATERIAL_AUTHORITY
限定当前冻结的纯Java研究源码、B2b/I1/I2/H3/E1视图，**不是MC真实地表或地下材料系统**。没有新算法/分类、没有生产文件修改、不运行游戏、不授予远程写或发布权。实际审查表明无权威材料输入，必须明确未知。作者gate源码SHA b9f506f1a56ba4a8b876a520a2a0d0b5a507f820302ea3e08d311e44a1c5b6c5。

## 原源与数据责任
- TectonicContext.Sample plateId/plateFamily分站机制，不是岩性。CrustBackground（drifted prepair）与PairCrust/LateCrust只提供旧crustProxy及形态支撑，LateCrust明确不含实际land/sea、物理厚度或岩性。
- IsostaticBase.Values nominalDensityProxy、nominalBaseThicknessKmProxy 仅进入名义浮力/高程机制，不能把低密度/高crustProxy命名花岗岩或土壤。SedimentBase.Values land/afterSagY，LandSag.sed/marineSed为旧形态压低权重而非真实搬运、沉积成分、有质量/体积库存。真实负Y实际LandSag optional为空，不是沉积量0。
- MacroHeight.Values热点/弧/核心修正参与raw宏观高程；非喷发时序、熔岩物料库存、矿物、露头、覆盖岩性。NonVolcanicMacro几何nominal地壳不是实际垂直地层。MacroGrid4只插值高程，H0.prior持原public grid source，raw同点仅旁路诊断；对齐时raw与public可逐位相同但仍不是材料权。
- H0/WholeBlocks仅有床边界与独立water evidence；UNKNOWN不能改成dry/real water。H3为明确假设供给的体积诊断，不赋实际水。LandResidual.KNOWN仅调用方数值stock并非真实soil；E1为MODEL_ASSUMED、实际publication拒绝，不可借用为天然地表物料。
- 原105冻结源、43 fixtures独立完整SHA锁原样，相关原+候选115份Java源码补充扫描未发现Minecraft BlockState/岩性/土壤等有类型权威；具体数据链、私有Sample数据构造与上述API记录审查为主要依据（不以字符串缺失单独证明）。电脑Q5/Q6实际Minecraft adapter源码不在这份冻结范围。

## 独立实测
1. 独立真实原I1 runtime：六固定绝对点×原reference及B2b，12列。四模式各237检查、48拒绝全部exit0，无stderr，stdout d9aedb5469298884fdd1e6b6658e65c8b420755195aa238651b93627f421fbfb，独立oracle TSV cfa0f53844de061ccfe3c34c4d545a4a1864c08e4f8442ec105f8c33aa74dd18。独立单点原TectonicContext.macroHeight，另rawMacro/公开prepair/pairCrust/lateCrust重取，对照raw链实值；真实source world+coordinate+stage核对。同seed异rules、错column prior均拒绝，8个已有I2锚macro/H0/firstFree与独立旧I2数据逐位。
2. 作者gate实际自编2 class与作者逐字节，489 I1+I2父类、另4个新独审/作者类，合493个无重叠FQCN，major65。旧456 class只有WorldKey、NonVolcanicMacro是既有B2b替换，其余454逐位，M1无旧核心变化。
3. 四模式实际作者gate独立复跑每模式4389 checks（4096冻结fixture行schema，293其他项）、30 invalid，exit0，stdout 300e98d41140cc2fbdf98573885a392af596927e0ee70e6e645e81cd0c7b1c64，TSV cc918bcbb5571dc8ddf87e2a9483773c3e45e07108869244763e10214c637673；与作者真结果逐字节一致。12真实行×51字段/状态断言每模式612项，逐项与独立oracle及原契约精确比对。I2 fixture受控只加末尾换行，实际exit1，明确exact I2 oracle identity失败，没有诊断TSV，保留stderr及无输出检查；这是研究gate拒绝，不是生产结构化错误API。
4. 4个BILINEAR非对齐点（双seed、双rule）全部raw≠grid：Gold(8193,−11263) raw139.27779926654、grid/H0 139.27477356152，差+0.00302570502g；42(−23039,−10751) raw105.23685371658、grid105.23719372050，差−0.000340003918g。B2b对应差值不变，强丘陵原宏观/H0降5，原proxy仍相同，不能把同一proxy当唯一地表岩性。8 aligned raw/public逐位。
5. 42(−9168,−6244)真实raw/public/H0 −52.24911648814，late crust proxy约0.1463、nominal density2.92597489481、thickness proxy10.06867618、landSag NA；仍无实际水，不以海基准推水或真实LAND/SEA。42(7680,−7424)真实热点高程贡献42.91032022473，B2b前后核心修正−1.15255578809→−1.12354083003，H0 71.80683198048→70.56413945408，热点贡献同值；两行全部材料UNKNOWN，并不证明存在某种玄武岩/土壤。名义密度/厚度代理在两规则同样保持，材料单元没有来源。

## 裁决与下一步（保持最简）
可读的宏观地质代理不等同可以输出材料。实际岩性、土壤、垂向层、active stock、矿石、材质ID、生物群系、颜色8字段均是UNKNOWN，水也是UNKNOWN，无head。不要添加人为rockType默认、按Y/热点/坡度一键材质表、不从H3/E1接收假设库存，不从raw与插值H0的数值相近推同一材料权威。
Q6真实Minecraft后续可以先证明**既有原版方块/材料与矿石行为未被诊断层替换**（是待验证建议，不是M1实际测试），按运行所有权与已登记资料核实生产生成器真正产生位置和原料。若须改变生成机制/引入统一材料权威，应单独定义物料来源、垂向层、取样尺度、天气/侵蚀/地形因果、MC实际材质映射、存档/矿石原机制不受破坏、回滚及多seed可测验收；不要为解决小缺口添加大型模拟。当前无真实材料版本可发布，HOLD；只读诊断PASS。停止写入。
