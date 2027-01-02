# B4 独立强复测：Hn最终床上游权威资格
**PASS_READ_ONLY_SOURCE_ELIGIBILITY / HOLD_NO_HN_PRODUCER_OR_SOURCE_STOCK。** 唯一真实已接入是初始H0，不是最终床Hn。没有真活动层/岩性/库存，Hn不得数值化或换名H0/条件残差。无真实生产、MC/存档、远程写入。
## 1. 实际冻结代码责任链
锁原b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3，105源码、43 fixtures、456原class均逐项SHA一致。经核心与research文件实际调用链核验：
- InitialSurfaceH0.generate只接受原Mapping/expected完整revision+MacroPrior的同profile、绝对column；其private Sample实际构造BedCandidate与独立UNKNOWN WaterCandidate。当前冻结核心/research的真实BedCandidate构造入口唯此；InitialSurfaceH0.STAGE明确初始候选。AirReferenceScope.sample调用实际原public MacroGrid4再原H0并保留真实私有owner。没有经验证的后续实体Hn生成入口、沉积/风化/土壤活动层owner或LandResidual→最终BedCandidate桥。不是仅据字符串未出现作结论。
- SurfaceContract.CandidateRevision、BedCandidate、WaterCandidate是允许caller合法构造的记录；discretize验证数值、metadata和坐标后算整数候选，不认证实际生产来源。原算法允许相同rev任意合法床面有设计用途，此非原kernel bug。若为最终源设可信资格，不能接受裸同rev值或标签代替唯一生产者。
- 地壳→NonVolcanicMacro / IsostaticBase / SedimentBase / MacroHeight产生真实形态计算及名义密度/厚度、land、sed、火山、起伏代理；M1原完整审查与B3原data证明这些**不是实际LAND/SEA、岩性/层序、自然物料数量或可用库存**。raw和public grid相近/对齐也不产生第二权威。I2只是候选整数地表，不是实际block。
- LandResidual.Cell公开opening输入 worldZ(这里是垂直世界Y)、area、Domain、Stock和厚度，Stock.KNOWN源码明确caller supplied numeric not verified physical soil；KNOWN_ZERO也不能靠假标签自证。未知没有数值厚度与B/V，MODEL_ASSUMED明确条件。每格精确bedrock volume datum B=(worldZ−H)A、mobile volume V=HA、单位world-block²及world-block³；真实Y为(B+V)/A，实际投影不是下一轮重新开账输入；alpha无量纲，referenceLength世界格，并非真实演化时间。原核心中的exactMobileVolume/BedrockVolume另由CheckpointCodec存储，没有地表最终床消费者。LandResidual.solve结算给定数值与拓扑、状态可取VALIDATED_CLOSED，不给初始物料的物理资格；公开Result、Settlement亦不提供可信初始producer证书。
- FaceTopology与EpochSettlement.prepare做真实有限矩形共享面/owner/graph/版本/epoch及精确旧库存一致性检查，内部LandResidual.step仅VALIDATED_CLOSED允许给出研究结算next；CheckpointStore.initialize接受caller初始Snapshot、commit原prepare后仅VALIDATED_CLOSED可原子replace，CheckpointCodec检查exact B/V与投影，保护的是该研究账的持久性/重放而非自然来源。不能把存档/核账证据误认实际Hn。
- E1既有原真实H0仅建隔离假定LAND/1格stock、mobility和封闭周界，制作MODEL_ASSUMED，未知库存不补0，原结果PROVISIONAL_NO_PUBLISH、publicationCheck.next为空，原源SHA5d897b755967eb0557d26085f20519997aa5df22ada90cb425487c928c4a9da7。独立本次仅2×2小子窗重核，不重跑历史。H1/OB/H2条件热力与人工水槽/escrow不是实际固体库存，H3人为供给1/256 world³是水量诊断，不能借为泥沙或真实降水；H4a真实data尚HOLD；H5/H6/H7只是原H0有限几何、裁窗及候选D8/整格局部关系，不发Hn。B2b有实际地形参数研究owner，但未成正式生成规则；B3低缓几何诊断不是最终演化床或生存资格。电脑实际Q5/Q6另有工作，此份冻结版本不能证明原版材料/矿石/洞穴真实行为。可保留原版机制做实际MC试验，但属于待证业务路线、不得自动声称Hn。
## 2. 独立真实源及强反例
两实际B3固定2×2：Gold 6542668978087074185(20480,9216)，42(-9264,-6176)，reference、p1、原160/64/304 mapping，实际8真列。独立真实采样与B3完整冻表bcc83d84fd2b7b802979b96364ff6cda09e34d0edabe8f2a16e4614700312c9c中macro mode/数值、H0、firstFree逐位；Gold实际四格firstFree均68，42四格50/49/51/51；ALIGNED/LINEAR_X/Z/BILINEAR/VOLCANO_EXACT均真实。真实水、实际物料、Hn持续UNKNOWN，HnHex=NA，无假0。Gold高于63、42低于63仍无真实陆地/海域资格。原依据是候选读数，不是实际MC。
独立B4AuthorityIndependent在冻结E1 runtime464（原456同）编译后ea/da各70检查/40非法拒绝，8实际+14控制，exit0、各输出逐字节同。实际独立TSV SHA b7ce160b7e5a79feadc97706274a0b32436f02f0c3c182160ece6bce25e330d3。控制TSV SHA2346a2304fb1bb927b647c38cbbcb0a8ab7131539cf481064a848be882424962。关键控制：
1. 8真实座标上故意构造新CandidateRevision伪Hn标签、自造BedCandidate数值(H0+.25)及匹配UNKNOWN water，原discretize可接受同合法datum。这只证明公有数值转制，不是Hn真实许可。旧expected、错误seed/epoch/coordinate、真实原InitialSurfaceH0.generate配错revision/坐标均拒；实际genuine H0不变。
2. 两实际2×2 E1未知stock→opening无数值B/V且拒绝发布；假定1格MODEL_ASSUMED→原PROVISIONAL_NO_PUBLISH、publication拒绝。用同一真实H0、同一人工1格厚度、原E1同caller stage/version且同完整拓扑、单owner，**仅在隔离纯控制重新构造公有Cell把标签由MODEL_ASSUMED贴成caller KNOWN**。原EpochSettlement.prepare确实给VALIDATED_CLOSED、iteration1、非零活动层转移且4 world³ stock精确守恒。不同原assumed packet与过期iteration正拒绝。这不是修改E1或绕过实际生产系统，没有数据发布；正是反证“数学结算通过=自然来源”错误。不得用这一控制制造真正final bed。原kernel只负责调用方已声明数字的代数/事务条件。
3. 独立area4 cell Volume B+V≠高度；Gold数值268.214094357507…除4才H0 67.05352358937675…；42 196.872317406996…除4才49.21807935174911…。不能用广域单元体积直接名为Y/h0或无明确单位换算将kg、水量拿作世界格层高。
首次实际工具attempt云机offline，CreateProcess recovery timeout45s、无文件创建/测试执行；恢复后才真实运行并保留成功退出。没有掩盖掉线或把设备故障算地理算法验证。
## 3. 最终作者冻结gate独立复现
B4FinalBedAuthorityGate.java SHA84f911adefe4e9f06e1a5729e63695fd5c787792555c92c5530f6d6b96bb5e79；纯研究单诊断。独编3新增类与作者逐位精确、原456+3=459唯一FQCN；四种ea/da正逆序均118断言/10非法拒、8真实H0、2bed控制、6stock控制、实际HnProduced=0；三TSV和stdout与作者逐字节一致。直接核独立实际8×15字段=120精确，2bed及6stock控制分类精确。作者受控同revision相等值及+1不同数值、伪Hn标签均被数值转换接受；发票不可冒充上游。单格caller KNOWN完整sealed，alpha0真VALIDATED_CLOSED/no motion，其余MODEL_ASSUMED/UNKNOWN拒发布。独立两2×2反例补足非零运动证明仍不是真实来源。作者实际输出SHA：
- actual.tsv 34d4521ff3d488f08eaef3a376fe9f538beb4647645919a66438a91841d408c9
- bed-numeric-controls.tsv 741c44478c00c6b9b58ca34971973f490cc8ffc4553ab1c90dcaa026cc5590c3
- stock-numeric-controls.tsv 5962e63a4eabe7fb8936b311453e2fc1176e2bab0213e8ae0f48feb969b1ebd9
- Stdout6463c2946b7a2971bcdf77373314d8e308d53e0879757f44108116bf52f3f1c4；独立控制stdout a7b4d18cf3975a9a76a3c7ed92ceb89512ad0e5631a02bf2ffb927b026da5a3b。
篡改B3冻表仅加一LF，冻结作者真进程exit1（B3 frozen table mismatch），创建结果目录之前拒绝。原证据未改；保留失败日志/exit/篡改hash，重复大文件不存入归档。
## 4. 最小硬缺口与停止判定
(1) 真正经过授权且有因果与地理依据的物料producer，唯一归属同WorldKey、绝对单元、纵向datum、尺度、版本与epoch。程序化地理模拟不要求逐米复制现实，但必须明确模型、域/岩性或未知、库存量/有证据的0、基床/活动层。不能从旧proxy/H0、水槽或已有MC材料直接伪造自然stock。
(2) 明确同一单位的一次真实获批演化步骤和边界/实际库存/供给、风化/搬运/沉积责任与测试，复用已通过的数值结算能力；真实水/时间没有证据不得宣称水蚀。开闭状态/跨域边界不能靠封闭crop硬造。若只实际建模一部分过程，Hn也需明确其阶段性局限。
(3) 唯一真实producer发出演化后的B/V与Y，完整父源和不可变所有权/版本，单位转换明确且防回灌/重复/异身份，之后才由原discretize和MC消费者只读同源。不得接受公共裸height加Hn标签，也不得把数值零变化当证明已完成演化（理论Hn可以等于H0，但需要权威证明）。
本轮没有真的Hn，返回UNKNOWN/无候选，无必要先造新的框架或算法。优先现有真正MC集成验证，明确暂用合法H0初始候选地表并保留实际原版材质等另验；此并非Hn。无需继续重复低阶模拟。源码未改、无游戏/性能/文件checkpoint/远程写入。
