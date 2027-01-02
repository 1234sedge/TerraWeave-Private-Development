# STYLE-001 B2a｜独立复测预登记
范围：旧 A′ 固定源锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。仅研究真实 NonVolcanicMacro hillRelief 的 1→0.75 条件重算，不接生产主源、不改 H1 / OB1–4 或 B1、不宣称完整西欧风格，游戏仍 HOLD。
- 原始源调用链：NonVolcanicMacro.sample/fromSource + climateNodeGeometry 及 guardedCenterModel → 原 compose → MacroHeight.complete / Volcano / cap → MacroGrid4 → H0。单个 center 的无显式火山条件计算不能成为新的公开宏高权威。实际地壳基底、Airy/岩性、原有造山、火山与气候支持均禁止修改。
- 原始 hillRelief = hillProvince*100*.20（hillProvince>0），原门控使用真实 suture/uplift、land、crust、沉积与山地幅；不是负侵蚀或真实物料搬运。
- 冻结真实样点：旧 volcanic-visible-native.tsv 中 Gold 和42 的所有56行，所有 tags 保留；此外每种子第一个 HILL_PROV 锚中心 p=1 的 5×5邻域。旧样点若重合亦报告，独立测量不重选最有利区域。另测海岸、显火山、海洋零适用；旧原始 native raw/full 逐位。对照原始 source/class 哈希。
- 数值 oracle：不重算/改写地质。保留原基底与所有旧几何分量，仅 hill=0.75*原hill；其余合成按旧表达式。旧 coastGate 根据新 pre-coast 地表与原 coastCrust 二次计算；bell 及最终高度以独立高精度核算；原现有 noise 仅作为确定的输入。分别核旧/new tect/detail/cg/coastRel/raw，零hill不变。无修订 H0 的新证据。
- 对抗：非法 scale、null/外来身份、伪造或错 owner source、旧 sample 重复、缓存顺序、线程隔离、默认原值。若接口不接受这些参数则说明不适用而非编造反例。真实两seed实际变化，以及非 hill 原始样本未变；观察海岸邻域连续性，不把局部数值差断言为全域形态/坡度改善。
- 完整旧原字节验证：独立重编译 overlay（若有）并核明 classpath 唯一定义；旧冻结 source/class 文件仍原哈希，实际旧 raw/grid/climate/volcano 相关历史门禁；候选旧路径应输出相同 bit。没有重跑游戏/完整供水/存档/性能；仅本轮明确关联门禁。
