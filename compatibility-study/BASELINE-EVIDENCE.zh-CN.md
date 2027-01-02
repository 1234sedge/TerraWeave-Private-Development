# 固定基线独立核查（非生产修改）
来源：GitHub `c262bfdb6a9ac47a4be6c9b37a43efab6b420d07`，父核心锁SHA256 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；本轮归档已核验全部新路径。Q1固定诊断目录为 `snapshot/baseline-02d90ae/q1/`。

- `build.gradle` blob `6b3dc7fd12a9f893a42e0e044b89a3aaaa1efe72`：ModDev 1.0.24，NeoForge 21.1.268，Minecraft映射1.21.1、Java21、引用 `../payload/src/core`，无第二核心源码目录。`neoforge.mods.toml` blob `a791ae1810d42f75c64e621ef9eb261dacc60e43`：Minecraft `[1.21.1,1.21.2)`、NeoForge `[21.1.268,21.2)`，明确 DIAGNOSTIC/NOT PLAYABLE，声明无世界生成或注册表修改。`DiagnosticMod.java` blob `ee292dc78f706646428cd3d00c094a066d5eb5be`：平台依赖仅诊断层的 `net.neoforged.fml.common.Mod`，引用 WorldKey/SurfaceContract 并日志，不读写世界。
- 最新归档父核心36 Java；本轮以Temurin JDK21.0.13.1执行 `javac --release 21 -d <new-classes> @core.sources`，退出0，实际259 class，259/259 SHA256逐字节与父源锁相等。`jdeps -s -recursive <new-classes>`退出0，唯一依赖 `java.base`；全105源码的456冻结classpath实际 `jdeps -s -recursive`依赖 `java.base`、`java.management`、`jdk.management`，退出0。对105 Java和OB1–3实验新增实现源码进行核心平台包字面扫描，无 `net.minecraft`、`net.neoforged`、`net.fabricmc` 或 `org.spongepowered` import；这不等于证明任何未来游戏版本兼容。
- `pilot-root/payload/src/core/tw/core/WorldKey.java` 是不可变记录 `(identity, seed, dimension, rules)`，仅校验文本非空；现有 `CheckpointCodec`/`CheckpointStore` 是研究区域状态checkpoint，不是已完成Minecraft世界级迁移或通用DataFixer。

**结论：** 纯Java核心平台独立性有实际编译及字节证据；Q1仅为1.21.1编译诊断历史证据。尚未实测1.21.4、其他MC版本、Fabric、旧真实存档跨版本迁移或跨版本FULL区块，不能填PASS。真实版本号与工具链要在实施时按官方可用版本核实。原研究源码未修改，未运行Minecraft、未更改现有协议。
