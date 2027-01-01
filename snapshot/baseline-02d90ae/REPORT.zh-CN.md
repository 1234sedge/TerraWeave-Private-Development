# TerraWeave A′｜S2 47：统一Checkpoint安全事务与Windows可选侧层
**专项真实研究候选，整体HOLD，不是Minecraft安装模组。** 唯一上游冻结46 ZIP SHA32595cb7e7ab05a342ac73749e4e14f849c488821a09ffbd0989dc3c8f7538af、源锁9df2f50f29fde19f3a9910ad9ea7f5e00ce9b5cc63f00d5f3e50e896a58a0641。云环境重启后的已交付46源码/所有必要fixture恢复全部逐SHA，重新执行旧46组、实际402类全部与原交付逐byte相同。尚未归档旧水汽overlay中间品不可取，不假称已合并，不恢复水汽。本轮用户要求优先工程风险，独立Windows v2/v3均暂缓直接合并，继独审批准**仅用最终v3b精确核心**。

## 一、真实跨平台同根因，不是新地貌功能
CheckpointStore旧Unix在已有正式权威land.chk却缺稳定sidecar时，commit的CREATE会重新发锁并发布；重复initialize虽然报错，也可重建缺失lock并使后续提交变可用。Win v2相同缺陷已经真实红16断言；此外纯core默认Windows read可读已初始化的显式Windows存储，绕过协作reader协议。该读导致外部reader阻塞原子替换时应安全失败，不能宣已经发生数据损坏。

独立原46真实Linux红证：三个新自造fixture正常初始化、所有句柄关闭之后只删除各自自己的测试land.lock。精确原Unix gate实际exit1（expected IOException commit existing without lock）。独立两fixture直接commit和重复initialize报错→之后commit都实际重建lock并发布epoch1 canonical SHA 9bfe2bc368850b6cc0d8fa34504c1c45d70e6e3c8e6b839132ca5349209a7925（原epoch0=db25c18d9308ae43974074b63a13f39126ebf8a7d61919594069fad54b5c182b）。已证丢失稳定锁后旧协议可重新发布，未证同时双writer成功/数据损坏，不夸大P0。本包保留原红控数据证据链接与单独原创fixture，不触任何用户正式存档。

v3b核心严守同一种事务协议：
- 同一JVM原Semaphore、同一稳定sidecar FileLock；只在初始化且真实确认target不存在时授予创建sidecar的资格，两平台在已持OS锁后再用严格notExists确认。未知目标状态不等于不存在，commit/read不能创建缺失稳定lock。
- 正常Unix无锁的原子快照读取保留，但必须真实支持Unix属性；Windows默认未经验证provider不能绕开显式Windows协作reader。旧POSIX真实单链接与NOFOLLOW检查、原子move且无fallback保留。
- source文件唯一更替为独立工程审查批准的原样v3b CheckpointStore.java SHA220dbe34053a6bf72839764a8b7e29501a2cc72e47c08a421ff6ec74b39834d1（原18ccc4cf...），包私有可信platform seam无JNA或公开任意provider注册；未来必须由实际adapter明确选择专属可信目录与支持profile，非敌对同账户安全边界。
- 返回明确FAILED_NO_PUBLISH与IOException不同，原子move后可能cleanup/lock/resource-close抛IOException而已经发布；调用方必须回读真实权威epoch与manifest协调，不盲重试、不修改公开API、不新造异常框架。真实不合作Windows读流造成AccessDenied是实证的**具体失败**保旧bytes，不能推断任意IOException都未发布。

## 二、实际Linux默认纯core验收
Linux候选初次独立overlay与完整clean47使用相同精确候选字节。原全46包括a220be...海源、fdd371...方向、b38d35...datum和a32ef...分区等完整实际旧地理/路径SHA严保持。新增一Checkpoint平台验证组由三个隔离测试组成；独立真实：
1. CheckpointUnixCompatibilityGate — 新旧46/v3b均47检查/5预期IOException，完整输出逐byte同。默认classpath确定无Windows adapter或JNA。实际老打开reader在原子替换后仍读完整epoch0，重新打开真实epoch1与Windows canonical SHA相同；真实sidecar硬链和符号链、target符号链拒；两本地线程+另一写JVM+预先持有真实OS锁的外JVM恰一有效发布、独立重启回读准确。另原完整Slice03Gate 16014检查、10000微步+5904重启路径实际全过；未把过去旧测试缩成形式门。
2. 原精确gameSol UnixCheckpointProtocolGate — 17实际断言，原46真实red转为green。已有checkpoint缺lock时原合法Unix无锁只读仍可读，但连续commit/重复init/再次commit均拒绝且缺失稳定锁不重新创建，epoch0原bytes完全保持；非regular target与未初始化commit不造锁。
3. CheckpointOutcomeRecoveryGate — 48检查，受控故障显式属于合成信号（不是实际Windows CloseHandle出错），实际Unix真实文件I/O、FileLock、checkpoint原子rename与重新打开权威：预出版verify失败保旧epoch、清理pending；真实出版后实际release再故意抛IOException，真实权威epoch1、旧manifest重提拒且新manifest合法下一步；真实初始化后故障亦重读初始权威、重复初始化拒。额外**在实际Linux UID1000观察到真实UNKNOWN存在性**：测试自有目录内已持真实OS sidecar锁，临时移除该目录POSIX搜索权限（未改其他任何权限/ACL），真实Files.exists=false、Files.notExists=false；严格锁内已证不存在条件抛指定拒绝，无覆盖，finally精确恢复原权限，确认旧bytes、无pending。Windows实际UNKNOWN未见证与Linux实际见证分别记录。

完整source lock 94源码（36 core）、417class（原402类仅CheckpointStore.class有意改变，401原类完全byte同；4新增内部core class、3新verification源11 class）；43旧fixture不变。只有该一core源有意变更，旧地理算法、现有来源范围和旧其他源不改。原老46与正式47全门实际日志及所需fixtures随包；纯Java21默认classpath没有com.sun.jna、Windows layer或Windows verification。两原类型拒及新portable静态11全部保持。Portable staging用已逐SHA验证的真实payload源复制至独立测试位置，构造同内容备用的**合成staging测试lock**，完整成功stage后错误SHA明确拒且无输出；不因为丢失历史外路径制造假失败；旧脚本与历史证明归档，正式source-lock来源意义不变。

## 三、Windows仅为明确可选的已经独立验证的侧层
独立v3b原证据ZIP（154,058B，SHA0deaebc44b5ff4a3f8be022d599147cba24463d618a91bc963aa982a448ff8f2）原样附随，41项/40 manifest真实验真；真实独立NTFS x64、Java21.0.13.1+2、已在官方MC目标缓存的JNA与JNA-platform 5.14.0 (b0) 固定SHA。实际四个独立进程：108原Windows门、37统一事务门、2无JNA拒、14确认存在性门，全exit0；分别记录161项真实检查，不称一个合成单门。Windows现有目标、真实外部不配合reader、硬链、junction、跨进程/同JVM提交、重启、明确无JNA拒；v3b真实Win已验证known-present/non-regular等拒，限制ACL/独占句柄的实际尝试未使两存在询问同为false，原日志明确UNKNOWN_EXISTENCE_NOT_RUN；此处Linux的UNKNOWN实际见证不挪作Win证据。敌对同账户TOCTOU、symlink权限不足未见证、断电目录持久性、实际系统/网络盘或其他环境均无推论。

optional-windows/目录仅含已审核v3b精确平台源及3项Windows测试源、绑定完整47锁与六core/二旧验证源的独立manifest、固定JNA SHA与显式运行脚本；不在默认payload任何编译role内，不自动加载、不下载、不发行第三方JNA JAR。脚本是从已有Windows实测原runner迁移为本包精确payload选择的独立入口，**这个整合路径脚本未在Windows执行**；原完整v3b精确独立runner及四真实进程原日志保留于原证据包供对照。实际NeoForge类加载/模块JNA可见性、服务端、安装、正式存档、性能及兼容性均NOT_RUN/HOLD。

## 四、复现与交接
从ZIP解包，Java21，输出目录必须新建：
    python3 payload/research_entry.py verify --payload payload
    python3 payload/research_entry.py build --payload payload --out new-build --gates
    python3 -OO portable-static-negative-test.py payload

verify-transition.py 接收旧46 payload、新47 payload、旧46真实classes、新47真实classes、optional-windows五参数，核精确来源、全部旧fixture/编译class与optional独立依赖。来源历史路径在记录中保留，云重启后以独立payload verify/build作为自包含复现入口，不假称未取回历史工作区全部文件。

可选Windows独立隔离测试须显式执行（只提供真实自己测试目录，非游戏存档）：PowerShell optional-windows/RUN-WINDOWS-OPTIONAL.ps1 -JdkBin <实际Java21/bin> -Jna <实际已验证jar> -JnaPlatform <实际已验证jar>，以附件platform-lock.json锁六核心+2旧验证+1optional平台+3Windows验证独立源，依赖SHA不符即拒，绝不自动加载；此脚本真实Windows运行及NeoForge loader待单独验收。

回滚：冻结46源码/ZIP未经覆盖；47仅研究候选。旧46独立Codex复评90/100、债10/100是原版本的独立估评；后发现这个共同事务协议实际漏洞，不应隐瞒。47修复经独立审查与实际46+新组通过后等待新版独立评分。任何工程分不能抵消仍未验的发布门。当前水汽研究、真实降雨、水域全球、S3/Hn再结及游戏本体发布继续未完成或暂停。
