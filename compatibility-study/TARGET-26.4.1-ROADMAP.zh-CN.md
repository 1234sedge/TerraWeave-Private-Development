# TerraWeave A′｜26.4.1 与后续版本兼容准备（V1.0补充候选）

负责人明确要求为 Minecraft Java 26.4.1 及后续实际版本做准备。当前只确定架构和验收方向，不启动移植，不更改生产源码、既有正式目标或存档；兼容状态仍 PLANNED / UNVERIFIED / HOLD。优先完成 MC 1.21.1 + NeoForge 21.1.268 + Java 21。

## 官方事实（2027-01-02 核对）
- [Minecraft Java 26.4.1 官方发布](https://www.minecraft.net/zh-hans/article/minecraft-java-edition-26-4-1)，2026-12-17 已正式发布；修复旧世界洞穴降雨、旧区块生物生成、地图表现等问题，说明旧世界升级与游戏版本本身也有关，不能由模组核心独立保证。
- [NeoForge官方Maven目录](https://maven.neoforged.net/releases/net/neoforged/neoforge) 已列26.4.1系列 beta 工具链，例如26.4.1.6-beta。该坐标仅证明可下载版本存在，不是 TerraWeave 选定依赖、稳定性承诺或实际构建结果。
- [1.21.11→26.1 官方迁移说明](https://docs.neoforged.net/primer/docs/26.1/) 记录游戏工具链 Java 21→25 及命名/反混淆变化；[当前 NeoForge 开发文档](https://docs.neoforged.net/docs/gettingstarted/) 要求 JDK25。未来目标实施时再核对精确 JDK、Gradle、MDG、映射、依赖、资源格式与注册表。
- [26.3→26.4](https://docs.neoforged.net/primer/docs/26.4/) 与 [26.4→26.4.1](https://docs.neoforged.net/primer/docs/26.4.1/) 是逐版本技术差异参考，不是完整 API 兼容性证书。

## 立即建立设计约束
1. 统一纯Java地理核心继续以 Java 21 语言/API 为兼容下限（release 21）；不得把 Java25 专属 API、Minecraft API、Loader 类型、渲染类型放入核心。若未来确需提升核心 Java 下限，另行进行明确的架构评估，不能破坏旧目标。当前36核心/259 class的独立构建资格不等于 Java25 实测。
2. 1.21.1 平台独立以 Java21、26.4.1 平台以届时官方工具链独立构建；产物、环境、映射和缓存不能混用。未来在26.4.1 Java25运行同一 Java21 core 的冻结地理输出进行双环境实测；不将编译器不同导致的class字节差异直接等同地理差异。
3. 保持最小平台边界：ChunkGenerator/Codec、动态注册表与资源映射、维度高度契约、区块线程/生成阶段、保存/加载等由对应目标版本处理。渲染和 Distant Horizons/Sodium 等第三方互操作另验；不为26.4.x提前设计万能多版本框架。
4. 首个可保存世界之前落地独立 generator/version/settings/schema/runtime/DataVersion 映射契约。默认延续旧地理规则、旧区块不静默重生成。旧世界升级只在独立副本实测，无法保留生成器或映射时HOLD；备份恢复只能恢复整份可验旧版本，不能承诺原地降级。

## 实施与验收次序
- 阶段A：先达1.21.1首个完整可玩版本的独立构建、FULL区块、双种子、NBT、性能、存档门。冻结核心和版本身份。
- 阶段B：经负责人授权，选一个精确第二目标（优先依据实际需求26.4.1或届时更合理的版本）建立**隔离**Java25适配与依赖锁。先核心在Java21及Java25的同规则数据一致性，再最小诊断载入、实际生成入口、真实FULL以及独立测试。不因1.21.1成功自动给26.4.1 PASS。
- 阶段C：若有真实旧可玩版本，验证旧→新完整副本迁移、回滚、旧区块保护、新旧区块接缝、群系与材质映射、跨线程/缓存/重启；明确原始NBT及允许的DataVersion语义变化。
- 后续版本按同一质量门和实际API差异增量适配，支持清单写准确MC、Loader、JDK、生成器及方向；不宣称 26.x/27.x 整系列自动兼容。

本补充与 LONG-TERM-COMPATIBILITY-V1、CORE-AND-ADAPTER、SAVE-VERSION-MIGRATION、INDEPENDENT-REVIEW-AND-CI 配套。正式采纳、生产写权、迁移真实用户世界和发布仍按既有审批执行。