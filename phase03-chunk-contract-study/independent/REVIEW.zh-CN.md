# I2 独立复测：PASS_FINITE_JAVA_CHUNK_READ_CONTRACT / Q6前置证据，产品 HOLD
范围：仅现有真实 H0 → 原 WholeBlocks + 整16×16区块绝对坐标的有限 Java 查询诊断；没有新生产层、没有实际Minecraft调用、没有游戏运行、没有生成写入、没有新方块、水、材料或算法。旧 I1 实际父runtime487类为依据，源锁定位最初冻结105源、43 fixtures。冻结作者源码SHA256 57b82ef499540d0e8f99c6f29e83e9ccfd130414fba6bbb195815fce34b3ed73。

## 验证实际结果
1. 原锁SHA b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；105源与43 fixtures逐SHA保持，旧456类中454原字节、两项仅B2b替换；I1 487类与5个独审/作者新类无重名，合计492均major65，作者新2类独编逐字节一致。JDK21.0.13.1+2。没有旧/新double-definition。
2. 原I1实际owner独立oracle以32×32绝对坐标光栅而非作者chunk枚举，Java余数纠正为欧氏非负，BigDecimal(double) exact CEILING。实测4096列+2真实负Y/不兼容datum，逐列真实完整身份与坐标/床/水/材料/未知/阶段等126976字段与作者TSV精确一致；未把高度图由名字推定。Oracle SHA ee61706281a38cc25ddea763748340cc5dc20fd2fd87b292819b87f2b656a692。
3. 作者源码独立重编并四模式 replay -ea/-da、forward/reverse，每模式41263检查/38拒绝，exit0/无stderr。完整块独立冷启动、同owner实际线程内session暖反序、2线程各自独立owner、跨线程使用同一session拒绝。所有原生bed/水/先验对象和值证据一致，不以强制高度相等掩盖真实邻接变化。四模式stdout SHA 3a016199ea7cb533bae421579015834948325196943370e99f2e27bb75cd353e、TSV a1cee49e7a647af97fc4b99f41e652b3038abb870874964f9b0b04fcdf020208，字节同作者实际结果。四次运行均独立比对126976字段，不把重复数当新增唯一列。
4. 独立原ChunkSupportBudget坐标oracle1164检查/66拒绝；直接调用候选实际地址与完整区块枚举724检查/71拒绝。包括异identity、dimension、seed、同seed规则及真实prior不可重标；整数极限/负x,z/零/边界、非法local及完整合法范围[-1875000,1874999]。+30M单点合法却不能声称该整正边区块可用；原模型公共研究范围不等同真实MC world border。无极边大窗采样。
5. 旧SurfaceContractGate在I1 runtime独立实跑93597检查、75拒绝、10498原始prior、12受控量化见证，stdout与作者旧门复跑逐字节一致，Controlled TSV 305913403cdca5c5994eea51fb10b28bfdbb8f93b5e5742b9297c6a3d33056c9；actual priors 58a660d54b3ce3f8db0faf193e7c8e84926d1c45b29fbadc2dc13c358c6d62bb。已有逐整数/±ULP、-Y、max哨兵、min空柱、薄水、不合法值、身份测试不重复新造。
6. 真实2×2相邻块每seed每规则1024列。Gold旧H0 124.75406227745152..149.0679854106565，新119.75406227745152..144.0679854106565；差值[−5.000000000000057,−4.999999999999972]。42旧102.14618794125174..107.98921316533449，新97.14618794125174..102.98921316533449，差值精确−5。每seed1024/1024 H0与候选整格边界变化，预登记强锚精确−5，B2b不是标签。此处局部减高不代表美学改善、全世界或河湖真实联动。真实42(-9168,-6244) negative macro/H0 -0x1.a1fe30c90bb62p5；first−52、highest−53，min0非兼容datum无候选整格，非剪裁到0。原H0仍全UNKNOWN水，未因低于sea就被当水或dry。
7. 核心算术discretize能接受同revision调用者伪造的DRY/WET，这不是权限漏洞在研究合同下的证据，更不是实际水权。作者受控fake DRY与独立fake WET（制造连续头h+2、算术2块）均实际演示原H0未变UNKNOWN/无水头/无blockCount，且本gate没有外部任意candidate输入接口。未来任何生产接口必须只接受正当来源，不可把 public WaterCandidate 自动当真实权威。

## HOLD和真实接入边界
firstAirAboveSolidY历史方法名易误解，只是最高候选固体以上的第一个非solid边界；它可能是水或exclusive-max哨兵，并非真正空气或任何具体Minecraft heightmap type；highestSolidBlockY=first−1仅非空候选。实际WorldKey/dimension/registry profile映射、地形适配层线程生命周期、真实Heightmap语义、BlockState/材料/水、生成前后数据、FULL、NBT、旧存档保护、性能均需PC后续Q5/Q6实际Minecraft测量，不能由纯Java数值检查继承。
无新算法、无新核心接口、无实际游戏、无生产/远程写。独审通过有限读取合同，正式整合、风格发布与真实生成继续HOLD。停止写入。
