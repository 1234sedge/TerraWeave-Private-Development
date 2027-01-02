# TerraWeave / A′ 研发入口（导航候选）

**当前项目仍研究HOLD；不要安装研究诊断JAR，也不要从历史分支误认正式可玩版本。** 本入口待项目负责人批准与独立审查；仅导航，不合并任何源码，不改变主线权限。

按任务选择固定提交。B2b 和 H1 共用 OB4 父基线，不能将两个分支的结果合并解读。源码修改权以最新有效交接为准。

| 导航 | 固定入口 | 说明 |
|---|---|---|
| 地形风格实验 | [STYLE-001 B2b](https://github.com/1234sedge/TerraWeave-Private-Development/blob/52dcf316bbe0a254189f32a568cdd952ad2a45ce/tw-style001/b2b/START-HERE.zh-CN.md) | 基于 OB4 的独立实验，核对宏观输出、火山守卫、气候支撑与 H0。保留原世界规则。 |
| 局地水文实验 | [电脑端 H1](https://github.com/1234sedge/TerraWeave-Private-Development/blob/5e7e7a52ed9a09befdc9917aced881506e857e1c/computer-h1-archive/START-HERE.zh-CN.md) | 基于 OB4 的条件水文诊断。与 B2b 分开评审，未验证二者联合运行。 |
| 后续风格试验 | [B2c 归档](https://github.com/1234sedge/TerraWeave-Private-Development/blob/161481d467088ad95c0e06f1ab9c688a2edc476a/tw-style001/b2c/START-HERE.zh-CN.md) | 保留失败证据，B2b 仍为通过的风格实验。 |
| 任务交接 | [H2 与 Q5 进度](https://github.com/1234sedge/TerraWeave-Private-Development/pull/4) | H2 从 H1 接续，按最新回执核对进度与授权。 |
| 共同研究基线 | [OB4 归档入口](https://github.com/1234sedge/TerraWeave-Private-Development/blob/6618dd4fe242617b7a76853925d4ec779fb42d2c/mobile-geography-archive/START-HERE.zh-CN.md) | 固定 6618dd4f，含 105 份父 Java 源码、43 个测试夹具及 OB1–4 历史 |
| 可直接阅读的固定父研究源码 | [pilot-root/payload](https://github.com/1234sedge/TerraWeave-Private-Development/tree/6618dd4fe242617b7a76853925d4ec779fb42d2c/pilot-root/payload) | 150文件源锁；不要将所有历史快照当同时生效 |
| 兼容架构 | [V1候选](https://github.com/1234sedge/TerraWeave-Private-Development/blob/29c08ec11902f60547c71fe59b7a802a2ab96273/compatibility-study/LONG-TERM-COMPATIBILITY-V1.zh-CN.md) · [26.4.1路线图](https://github.com/1234sedge/TerraWeave-Private-Development/blob/29c08ec11902f60547c71fe59b7a802a2ab96273/compatibility-study/TARGET-26.4.1-ROADMAP.zh-CN.md) | 设计独审，未实机兼容，不是新的地形版本 |
| 研发流水线 | [验证工具及效率规范](https://github.com/1234sedge/TerraWeave-Private-Development/tree/828b10c320ed306bd6a3da29f8f36dd3354c7d1d/efficiency-pipeline) | 固定专用流水线，候选规范与正式协议分开 |
| GitHub原生CI | [TW-AUTO-003 PR#5](https://github.com/1234sedge/TerraWeave-Private-Development/pull/5) · [固定CI目录](https://github.com/1234sedge/TerraWeave-Private-Development/tree/5ddfa22e99ea284cc8cdb5026da6a35b87c6504b/.github/workflows) | S2b3d.2a 固定任务已做正反例演练。目标为流水线分支，未覆盖 B2b、H1 或 main 的合并保护 |
| 现行协作协议 | [四Agent协调仓库](https://github.com/1234sedge/TerraWeave-Agent-Coordination) | 正式协议、权力及交接优先，不因本导航变更 |
| 历史评估入口 | [原 assessment 固定基线](https://github.com/1234sedge/TerraWeave-Private-Development/blob/3ec20c05f86ad428a4eb936c30f928fa2d274950/assessment/START-HERE.zh-CN.md) | 旧评估素材，非最新研究结果 |

新Agent先读取对应入口、源锁、现行任务授权及最近交接，不重复全仓搜索，不以不同分支中的近似文件替换当前权威。所有过去有效阶段与关键失败案例保持可达。需要改变源码/存档、任务写权、合并、发布等，走原正式程序。新版本仅更新对应导航固定SHA和状态，不机械创建未来版本空目录。

## 分支与 PR 索引

下表记录本轮盘点的 15 个分支。提交链接固定到盘点版本，分支名用于定位。后续更新只需维护变动的专题。导航分支通过 PR 查看，避免自引用。

| 用途 | 分支或 PR | 处理建议 |
|---|---|---|
| 默认入口 | `main` [d2b2c2b5](https://github.com/1234sedge/TerraWeave-Private-Development/commit/d2b2c2b5f3ee495007cd12d5f7af8aeecb865517) | 导航获批前仍为初始化页 |
| 导航草稿 | `docs/tw-clean001-authority-entry`  [#6](https://github.com/1234sedge/TerraWeave-Private-Development/pull/6) | 仅 README，等待独审与负责人批准 |
| 地理研究 | `research/mobile-geography-20270102` [161481d4](https://github.com/1234sedge/TerraWeave-Private-Development/commit/161481d467088ad95c0e06f1ab9c688a2edc476a) | 从上表 B2b 或 OB4 进入，后续 B2c 见上表 |
| 局地水文 | `research/computer-h1-20270102` [5e7e7a52](https://github.com/1234sedge/TerraWeave-Private-Development/commit/5e7e7a52ed9a09befdc9917aced881506e857e1c) | 独立保留 H1 及其证据 |
| 兼容设计 | `docs/mobile-compatibility-v1-candidate` [29c08ec1](https://github.com/1234sedge/TerraWeave-Private-Development/commit/29c08ec11902f60547c71fe59b7a802a2ab96273) | 保留设计与实机验证的区分 |
| 流水线 | `feature/mobile-system-pipeline-20270102` [828b10c3](https://github.com/1234sedge/TerraWeave-Private-Development/commit/828b10c320ed306bd6a3da29f8f36dd3354c7d1d) | 保留 CI 父版本 |
| CI 草稿 | `feature/mobile-tw-auto-003-ci` [5ddfa22e](https://github.com/1234sedge/TerraWeave-Private-Development/commit/5ddfa22e99ea284cc8cdb5026da6a35b87c6504b) [#5](https://github.com/1234sedge/TerraWeave-Private-Development/pull/5) | 单独评审工作流和适配器 |
| 冻结快照 | `shared-readonly-20270102-s2b3c22` [8a637e4d](https://github.com/1234sedge/TerraWeave-Private-Development/commit/8a637e4db1d394668d152ce17554f99b5e63a8cb) | S2b3c.2.2，保留源锁 |
| 冻结快照 | `shared-readonly-20270101-a47-s2b3c1` [404a3fc6](https://github.com/1234sedge/TerraWeave-Private-Development/commit/404a3fc679240be3f085b0be8ef994f9d56f4ce9) | A47 与 S2b3c.1，供历史复现 |
| 交接记录 | `handoff/mobile-20270102-010` [f20064ca](https://github.com/1234sedge/TerraWeave-Private-Development/commit/f20064cac683b98b086e2e9ece422bf34b8c0580) | 核对序号及授权范围，历史记录不自动续权 |
| 只读收件箱 | `tw-readonly-inbox-20270101` [20f93525](https://github.com/1234sedge/TerraWeave-Private-Development/commit/20f9352507e21dae0bf49b56b7bc24cab2ed0226) [#4](https://github.com/1234sedge/TerraWeave-Private-Development/pull/4) | 确认无待收回执再评估归档 |
| 调度试点 | `tw-auto-001-a1-a3-pilot-20270101` [208bdbce](https://github.com/1234sedge/TerraWeave-Private-Development/commit/208bdbceae33a63d6e06368ed0a345114829100b) [#3](https://github.com/1234sedge/TerraWeave-Private-Development/pull/3) | 保留试点证据，核对引用 |
| 派发测试 | `tw-auto-002-dispatch-test` [87155426](https://github.com/1234sedge/TerraWeave-Private-Development/commit/87155426b4d6cd4f613575d5681f03846f58cc6d) [#2](https://github.com/1234sedge/TerraWeave-Private-Development/pull/2) | 核对回执及依赖后再评估关闭 |
| 传输测试 | `tw-auto-001-transport-test` [455a58fa](https://github.com/1234sedge/TerraWeave-Private-Development/commit/455a58fa9fdef13bcaef6364e9a178e7bd00338a) [#1](https://github.com/1234sedge/TerraWeave-Private-Development/pull/1) | 核对回执及依赖后再评估关闭 |
| 非工程素材 | `dot-avatar-blue-whale-winter` [cf3e8a96](https://github.com/1234sedge/TerraWeave-Private-Development/commit/cf3e8a96454f78a8343968f0ac82fcf874db87de) | 独立保留，不参与构建或交付 |
