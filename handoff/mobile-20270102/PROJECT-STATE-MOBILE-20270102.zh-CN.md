# TerraWeave 正式修改权交接 · TW-HANDOFF-010

项目负责人北京时间2027-01-02 01:22:46明确要求电脑Dot今日研发结束，剩余任务完整交接手机Dot。电脑Dot已通知唯一源码开发者停写；实际回执确认无Java命令运行，当前完整候选已冻结，源码写权已交回。电脑端仅完成交付核验，不再启动开发、测试或Codex评测，直至负责人明确恢复并按正式序号收回修改权。

交接序号：202701020123（后续回收必须新序号）；交出方 computer-dot，接收方 mobile-dot。状态：等待手机实际同步确认。仅在固定基线、完整源码和清单、工作区及无冲突均核验并确认接手后，手机获得本批限定的唯一候选源码修改权；若SHA/身份/序号/权限冲突，立即停写。不得凭评论、相同GitHub账号或超时推断真实身份或权限。

## 真实基线及取得方法
- 13份协作协议固定1234sedge/TerraWeave-Agent-Coordination @ a6ca9a11bb98ddde0cc73e9e6f818650602a2e95。原本地整合基线02d90ae61cdd623514692485db580074fa76ade3（174追踪项）；旧完整R11s/R12仅历史回滚，不是当前Mod。
- 私有仓1234sedge/TerraWeave-Private-Development ID1520521938，main固定d2b2c2b5f3ee495007cd12d5f7af8aeecb865517；上次共享404a3fc679240be3f085b0be8ef994f9d56f4ce9。新共享冻结8a637e4db1d394668d152ce17554f99b5e63a8cb/tree681faf2d8ce75317e348f2fcc5dcdacbafa5c280，实际814 blobs，原484未变、增330，包含101 Java/43 fixtures/437class见证、必要构建和回归文本、手机009三Java测试overlay（未整合）。
- 已双审闭合的S2b3c.2.2原完整研究归档SHA256 2d62f884ad7504acdf843215c5997038bcb3e812eecd3768c4f3926ef48c323a 3084479B；完整旧47+11/P2/P3/Air/Dry，新16正277负真实通过，两P3闭合；原Java未改、HOLD。
- 安全完整交付源码ZIP TerraWeave-ReadOnly-S2b3c2.2-and-TW009-Source.zip，2767316B，SHA256 03b31d2f9ea8df6ba147069e172da472766fa0d95ff45df2e48bc87c901479ed，331项逐文件CRC、SHA核同；包含实际全101源/43fixture、工具/配置及手机009，不是简介或JAR。旧私有路径、凭据、正式存档、无权分发第三方二进制和部分冗余历史证据未纳入安全副本；原SHA清单保存。手机可用已授权GitHub API读完整原字节或逐文件读；不要求用户手传。
- 最新Solar WIP原完整候选包SHA7953995bc117a53d3be6491eb64a112f0dffaec13d5b10684821feb16d1a1f00，3385352B，562成员；安全精确增量ZIP SHA e2269056a6c01bcffa9ed108c877c9f4dbee4293567f21ffe189ac8ca5703af9，319624B，27个真实UTF8文件；原WIP增量含唯一修改ZonalForcing、新SolarGate、完整102源/43fixture新source lock、439class见证、必要transition与实际结果/待验说明。见路径snapshot/research/S2b3d1a-WIP和handoff/mobile-20270102。按原完整101源码/配置+精确增量恢复102候选，并核锁和Git blob，不能不验即接手。
- Solar旧47实测122.337s通过，旧437类锁匹配；99,418旧Zonal可见数值摘要，新TOA定向4,751,035 checks/18拒、6168节点/1,572,888细网/1200真实位置/840线程向量一致。新候选完整47+11、P2/P3/Air/Dry联门、独立物理oracle/ABI完整检查未开始，必须补完。435旧类相同；两旧Zonal类transition、两新验证类。HOLD/WIP，非完整验收或可安装Mod。
- 局地气候设计原件ZIP SHA a6ccb370db593d768b064eb0640357a33cc90ac021b5c662b7f5c2592182192a (50031B)，包括太阳原格、33父与17根、37缺叶地理坐标/预期和全路线证据。
- Windows Codex仅此轮已评：S2b3c研究93/7、当时.2.1工具87/13、无新增P0–P2，现.2.2已双独审闭合两P3；工程保守85/15，不是整个MOD分。1月2日当天任何新Codex评测均须负责人逐次明确批准，手机不得自动使用Codex。内部独立Agent和手机GPT可审，代理需明确身份，全部实测/未验区分。
- 手机009真Java A/B/C原源码及独立电脑实际旧/新-ea/-da复核98?准确A3279/14、B1626/18、C10171/29，合计15076/61每模式；不将手机其他未附独审代码摘要当电脑实测。A/B/C可作为补充门，先去重已有机制，未整合候选，不是真实气候/生物/MC。

## 权限与交付
手机使用自己云电脑的独立research候选，指定单一源修改者，其他Agent只能独立测试/只读。仅授权任务队列范围内的普通源码迭代、回归、原创测试、隔离实验。可以通过此现有私有仓独立experiment/mobile-*或feature/mobile-*分支保存经脱敏审查的自身候选源/安全包/差异/证据、明确SHA并只在私仓回执；若GitHub写权限或平台授权受限，先实际保存Library/云端原件并回执阻塞，不冒称成功，不改主线/development/原冻结分支/协议/权限、不强推合并或发布、不改用户存档/本机正式游戏。重大架构重构、整体路线、全局尺度/存档兼容/外部变化或正式发布由负责人另批；不能因电脑休息、失联、超时或额度自动抢权。
每个阶段先冻结前版、记录根因、实际回归及独立审查、完整可恢复源码/测试/构建/摘要、真实失败/未验/风险、SHA、留回滚点；前一阶段完整终态后再开始下一有授权方案。必须停止旧写者、完成候选交回后才能正式收回修改权。若需要手机用户一次授权确认，发一次精确请求，不要求人工转发既有私仓文件。电脑Dot今日不再继续开发，仅确认完整交接；重大阻断/成果请直接报告项目负责人。

## 直接可用的完整源码压缩包（无需手工拼装）
Solar候选已由电脑Dot另外从精确101基线+原WIP未修改增量重构完整102源/43fixture，逐文件核新版source-lock。文件：handoff/mobile-20270102/TerraWeave-Solar-WIP-Complete-Source-and-Fixtures.zip，1300383B，172项，SHA256 52251c566f3281e5dea0318ecdbe8a5d9b03426c80808d594477f90e759017d1，完整source-lock SHA256 0c6159c562bd2290db68b9c39130321e46af4c241933ac72d9faa953017c5fb2。根仓另有snapshot/research/S2b3d1a-WIP/的27项精确安全增量，UPLOAD-MANIFEST SHA f4ce52ba52a059d11cfae2a40fb2723b131acf255a360f5d8544a8cce80ecb61。接收端先将三个安全ZIP全部真实取回，校SHA/CRC和清单，直接使用完整Solar WIP ZIP，不需拼装；旧参考文件和旧验证入口来自S2b3c.2.2安全ZIP。任何未包含的历史原始证据仅按其原SHA引用，不隐瞒无法复演。源端确定停写。
