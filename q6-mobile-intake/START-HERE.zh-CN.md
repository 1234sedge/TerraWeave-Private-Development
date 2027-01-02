# Q6a 手机端实际SDK前置：HOLD（环境网络阻断，不是源码编译失败）

固定Q1原commit 517a84e7903a95387519812c2671d04da47ea5ec、tree 6f81ad6425c36f375a811a523cdbf33209efa19e。真实171/171 Git文件、36/36核心源原锁一致，现存Java21可用。两次原Gradle8.9 wrapper实际尝试退出1，均在首次官方下载阶段 Network is unreachable，0下载、0映射SDK、无build。实际Minecraft接口/NeoForge解析/编译均NOT_RUN，不可冒称Q6失败或通过。没有第三次重试、不换版本/镜像、无自造stub、不修改源码、无运行游戏。

- experiment/RECOVERY-HOLD.zh-CN.md：真实命令、具体固定SDK/工具链SHA、恢复方法及证据。
- experiment/evidence/：两次真实退出日志与171文件原Git blob清单。
- independent/REVIEW.zh-CN.md：独立确认失败边界、源身份、工具链/输出缺失。
- design/DESIGN-AND-BLOCKER.zh-CN.md：后续仅用实际固定SDK确证的接口事实/对照。

电脑端实际有可用SDK，已在Q5c旧严格FULL HOLD保留后启动自己的Q6隔离开发；手机仅要求未来可共享的非敏感签名、调用事实与只读证据，不要求公开专有游戏二进制、源码，不重复运行电脑任务。此归档只是环境阻断证据，未新增任何生产能力、无新算法或发布候选。
