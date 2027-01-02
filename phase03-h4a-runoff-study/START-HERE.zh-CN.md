# H4a｜有量纲地表径流资格与转换（控制算术PASS，实际数据HOLD）
固定地理父6618dd4fe242617b7a76853925d4ec779fb42d2c，源锁b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3，H3固定80e196cabffcd4d3798c15fdbe3d91f542e4344f，手机归档父1958d64207567659c85813c53793798a18dcb914。H4a不改生产源、真实水、存档、既定协议，无游戏/性能新测试。
- 官方ECMWF ERA5-Land monthly averaged MODA为水当量m/day，月深=r×Gregorian真实日数，不等于月总或by-hour；只选surface_runoff，total=surface+subsurface，P/e独立诊断，不重复扣ET，水当量不是实际水头。原始CDS数据DOI https://doi.org/10.24381/cds.68d2bb30 。可取得后按许可证归属。
- 公开官方文档已核；真正三地数组未取得，CDS实际要求登录，其他已查镜像或授权服务不可确认匿名获取。三个预登记地点、2020年12个月、5变量请求清单在design/ERA5-LAND-REQUEST.json，真实数据和类别均UNVERIFIED，不填统计，不使用模拟值冒充外部数据，不把地球格直接映射TW。
- 仅在固定真实H0范围上验证明确控制数字的无状态纯算术。显式尺度s=1/22 m/block（均非已确认真实尺度），p=1，V=r×days×s²；量子物理体积s³/256，逐格floor与精确物理余量闭合，世界体积用有理分母s³、无循环小数误差。不池化不同列余量；外部未映射、缺输入或超范围无产量。
- 作者四模式每380检查/83拒绝/4UNKNOWN/4溢出，8真实H0列；18单月scenario各4行，共72；两月条件见证4对相邻月份（8个唯一月ID），16个同列见证行。旧报表ID重名实证保留，R1仅修报表标签，不改核心。作者H5父472 class逐字节、16新增至488；独审从H3父470重建16作者类至486（不载入H5诊断门）；原105源/43fixture/456class锁保持。
- 独审76场景304行、3040 Fraction字段四模式完全一致，各552检查/84拒绝；R1另编复跑作者门四模式与776 Fraction字段核验通过。两月仅证明若未来合法同列连续期合计可产生额外完整量子，例1m .0029+.0031 m³=1潜在量子+余.00209375；22m 28.072+30.008 m³=1潜在量子+余16.48625。无跨期实际入账、持久防重、H3.route、真实供水。
入口：design/DESIGN-AND-DATA-QUALIFICATION.zh-CN.md、experiment/IMPLEMENTATION-EVIDENCE.zh-CN.md、independent/REVIEW.zh-CN.md 和delivery-docs。完整源ZIP沿用已验证父H5包；从根目录按作者REPLAY-H4A.sh重建。真实自然水源、世界物理映射、地表水头、游戏运用仍HOLD。停写交接，回滚仅弃H4a目录。

主Agent从独立完整H5父ZIP新目录提取后以完整Temurin Java21实际执行H4a source-only replay：初次环境默认JRE缺javac退出127，保留原日志；切换已验证本地JDK21（不安装）后重新执行真正clean构建105源码43fixtures、456原class精确、488唯一运行时、四模式原输出完全匹配，exit0。证据package-replay*.stdout/stderr/exit。父ZIP原SHA52216b8a8d1d4a1dfd2ac58a4d775aed7e63e26ecc0c38b63c79ba7ad678d454。
