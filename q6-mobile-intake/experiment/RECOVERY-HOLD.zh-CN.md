# Q6a 实际映射SDK接入前置：阻塞 HOLD
真实环境没有可供编译的映射SDK，停止，不编写/使用假Minecraft stub、不生成虚构编译结果、不启动游戏或服务器、不改现有生产/远程仓库。

## 固定源与工具链
只读Q1 Git对象固定commit 517a84e7903a95387519812c2671d04da47ea5ec，tree 6f81ad6425c36f375a811a523cdbf33209efa19e。git archive导入独立 fixed-source；核全部171个Git blob完全同，额外文件0。evidence/source-tree.tsv SHA632ab3e1888630d77d81b33db52edadf8d48349f09a965ae3fd40e44208c06e5。Q1原本文只诊断编译，不含生成器、mixins、registry、真实地形。其 README-Q1 明确历史 createMinecraftArtifacts 未运行，映射SDK外置，不可从本源码树重建推测现有方法。
Java Temurin21.0.13.1+2现存且实测；Gradle wrapper8.9；distribution官方 SHA d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab；ModDev1.0.24；NeoForge21.1.268；Minecraft1.21.1；Parchment2024.11.17。原 wrapper.jar SHA498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17，wrapper.properties SHA4c2158e858a54c55c5f8a2b508242b22b99f6fb6b6ffdee12131e9f1be116cff，build.gradle SHAe775c2fbb569dfe94936183e51ed079464a6a978e3cdd345ceed60c2b3a6f4c5，ARTIFACTS.lock SHA08dac3abcd9ecaff351bf1b5ad052ce1cc8153d040435246ff5897daaf32f13e。

## 实际失败
从独立fixed-source/q1，JAVA_HOME指向现存TW009/toolchain/jdk21，GRADLE_USER_HOME设为独立experiment/gradle-user-home，执行 bash ./gradlew --no-daemon --console=plain compileJava。
1. 普通权限真实exit1。
2. 授权狭窄官方依赖恢复重试真实exit1。
二次均在下载固定 Gradle 8.9 的 services.gradle.org URL 时 java.net.SocketException: Network is unreachable，未下载任何字节（.part长度0），无SDK、无编译、无API结果。没有第三次重试，不替换版本、仓库或全局工具链。两 stdout 同 SHA b015bad94021c46e84ee7fc5a9a99a842598a678369fbd51be611fa5781fec22；两实际 stderr 同 SHA393fb8bd49cca8c4d8ed4e80d4a7c7f41d8641a75e1156ae6610cf11200c24f7；exit文件均1。固定源码树前后逐blob核对，未见源写入。

## 电脑端本地恢复条件
不公开、不上传或传送受保护Minecraft JAR。电脑端如已有授权的固定缓存，仅在电脑本地单独工作副本核SHA后使用。原 ARTIFACTS.lock 中4个文件：
- neoforge-21.1.268-minecraft-merged.jar: f920ac29c36e6d8f6e2c7edffdb340cbe91cd4d892d8d14eaf53494672afec9e
- neoforge-21.1.268-minecraft-resources-aka-client-extra.jar: 8e9cf6f4b6eafb1c6bf745a67a61dd1736f31865cad409e5b2bec918667dab5e
- neoforge-21.1.268-minecraft-sources.jar: 3e41d1041cf3220b631b6459ede67fc911443f46a5b2c1ef7193fabcac51b5e4
- neoforge-21.1.268-minecraft.jar: cc662c36703b9e0d505c7b40e85350489b6618d17d6a106e164564861da17f2e
还需要固定版本 Gradle/ModDev 的本地授权依赖缓存，Q1原报告有84个classpath依赖，并非仅4 JAR即可离线构建。具体原版恢复操作见固定 q1/RUN-OFFLINE-Q1.ps1：独立副本，向既有脚本提供本地 Jdk、GradleBat、MappedArtifactDirectory；脚本检查36核心源码SHA、离线clean、四映射依赖原SHA与拷贝SHA，assemble -x createMinecraftArtifacts。只在电脑已有合法缓存且固定映射资料可用时运行；新生成SDK若hash不同，另记真实来源与版本证据，不冒充原Q1 SHA。手机当前没有所需SDK/Gradle8.9缓存，不能实编。
后续电脑Q6应核实际采样入口、原密度/洞穴、材质/矿石流程及真正初始化依赖，输出符号签名、实际源因果和纯读失败控制。此阶段禁止声称H0能安全插入最终density或保留所有原版洞穴。Minecraft API、真实调用契约、Q6a compileJava均UNVERIFIED，仍HOLD。未编写任何新的适配代码。
