# Q6a 独立验收预登记
用户正式批准首个可玩版本保留原版材质/矿石/洞穴；本专项只验证固定真实SDK与适配可行性，电脑Q5c真实游戏另行，不启动游戏或写生产/远端。不重复依赖恢复、全构建；作者唯一一次SDK恢复。 
- 输入Q1 git commit 517a84e7903a95387519812c2671d04da47ea5ec，真实树和36源SHA，固定Gradle8.9 distro hash、MDG1.0.24、NF21.1.268、MC1.21.1、Parchment2024.11.17、Java21。精确Q1只compile @Mod日志，README明确离线上次mapped artifact且createMinecraftArtifacts NOT_RUN，不能把历史Q1当新SDK/APIs或游戏验证。
- 若恢复成功，核独立读取真实JAR类/zip integrity/classfile bytes/实际resolved dependency identity, compile classpath至少真实mapped SDK + NF，任意自造class stub/local guessed API不算。独立最小javac/java编译签名测试；核实际ChunkGenerator、NoiseBasedChunkGenerator、NoiseRouter/NoiseChunk/DensityFunctions等原类，只报告真实可见签名/调用链；方法签名不明则UNVERIFIED，不能猜测强行实现。至少防错版本／缺失关键类或错误classpath。
- 功能范围仅设计：把真实H0读取与原版生成器保持分离；不得整列实心覆盖、按Y阈值改水/材料、全finalDensity扭曲或干涉洞穴/矿石/群系。复用原版机制不等于承诺分布不变。验证实际入口位置、插入只影响自然地形而非原版洞穴分支、缓存/world身份、单一既有H0与绝对坐标、材料/水UNKNOWN。试读／模块注册／GameTest等必须按实际测试明确区分。
- 若网络或合法SDK依赖恢复失败，保持固定锁与原件不变，记录实际退出码、stderr及具体缺项，HOLD_MAPPED_SDK_UNAVAILABLE；不生成伪class，不修改Gradle pins，不建议绕过EULA或掩盖真实API缺失。给出具体可恢复路径（授权电脑已验SDK或一次正规构建后的合法本地依赖，不公开分发第三方软件）。
