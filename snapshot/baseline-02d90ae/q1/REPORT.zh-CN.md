# TerraWeave A′ S2-47 Q1：NeoForge最小诊断构建（不可玩）

结论：已在本机Windows真实离线Gradle编译、打包并重复验证。**首个独立Minecraft目标API编译接入资格通过，真实游戏/NeoForge Loader、地形生成、可玩性及最终发布仍未验证。** 此JAR仅为研究诊断壳，不应装入正式世界或用户当前整合包。

- 原47文件3476947B SHA 9d4ff124beb6d7a0f026774e6b1ce7acf6455571415a98e183b9a6e21a8a6de8；实际全部94源文件锁一致；实际取用36 pure core源文件，每项SHA一致。
- 构建工具：已存在的Temurin Java21.0.13.1+2、Gradle8.9、ModDevGradle1.0.24、NeoForge21.1.268、Minecraft1.21.1、Parchment2024.11.17。现成映射游戏依赖4个JAR按SHA核位，未混入任何旧TerraWeave产物。直接运行安装好的Gradle（保Wrapper），离线clean EXIT0；离线assemble -x createMinecraftArtifacts，明确仅跳过已持有映射游戏依赖的NeoForm生成，避免重新下载Minecraft。源码真实新编译，不复制旧TW class。未重新验证NeoForm上下游完整重新生成、未下载依赖、未启动游戏。
- 首轮默认Gradle debug配置真实两次相同JAR（SHA5497def…3638），259份core class名与47一致，但3个完全同bytes/256个不同。已保留原日志及第一配置，未掩盖；调整本诊断项目debug为source,lines与原研究javac默认一致、加-implicit:none，不改任何地理源。最终真实两轮离线Gradle重编打包 EXIT0（10秒、8秒；3任务全部实际执行），最终JAR SHA完全一致。
- 最终JAR 413936B，SHA e14473ae708e65e618f9c2272c9ae4316f32e28ad2f2799ecaf2fa099c81fb16。259个47核心class **全逐字节等同** 原锁，新增1个独立诊断注解class，260个class版本均65（Java21），真实CRC、唯一条目；资源仅MANIFEST、neoforge.mods.toml与47 core SHA lock；真实javap runtime-visible @Mod("terraweave_aprime_q1")。只有一个独立modId，与Minecraft1.21.1/NeoForge目标依赖描述准确。真实compileJava classpath仅84项本机依赖，逐文件SHA，旧TerraWeave/Wegener二进制0。没有minecraft:normal、任何data/assets、preset/codec、旧材质/生成器、mixin、JNA Windows可选侧层或地形登记。没有假称当前已经载入NeoForge。实际独立Loader测试 NOT_RUN，Windows可选侧层实际Loader也NOT_RUN。
- 旧R11s、旧R12完整源各860项、原source archive/JAR与47 ZIP全量前后哈希无变化。未修改Git、主工程、旧mod、用户游戏/存档或EULA。旧项目Git仅历史E6/project HEAD f896e458bcd84a1c8a356b668520244811eea873 分支refactor/6e-equivalence、TW22 HEAD 3ae7e09eace882ce21c117bfaead78037a6e43ba 分支atlas-relief；均实际干净旧版本，不代表当前47批准commit。R11s/R12为历史完整构建归档而非现行Git工作树。 
- 本包不分发已存在四个Minecraft映射依赖、JNA或第三方游戏资源；需要独立权限取得已证工具链和缓存。原始完整旧源归档保留。用户Windows仅新隔离目录有此成果，没有安装。公开报告和源码不保留私人绝对路径；javap展示行已标路径脱敏，原本机raw记录保留。

下一步：授权真正隔离Loader和注册验证，先只用诊断壳，无地形；未来独立预设/codec不得覆盖vanilla normal，必须建立实际dim registry min/max/sea、完整WorldKey及正确早期owner；初始H0与MarinePotential不是最终床水，真实水文UNKNOWN，不可向Minecraft fillFromNoise供假成品。待终端数据、真实FULL/NBT、旧存档兼容、客户端及生存/性能验收后才谈正式可玩。工程健康分不因Q1编译成功自动加分。
