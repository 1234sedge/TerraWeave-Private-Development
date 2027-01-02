# H7｜真实D8接收者的局部四面候选几何资格（研究HOLD）
原地理父6618dd4fe242617b7a76853925d4ec779fb42d2c，原锁b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；H6父456d001b4f632aecee892ae91e88e4e0596ebb84。仅新增一项隔离诊断门，原H0/SurfaceDrainage/H6 receiver与实际水UNKNOWN完全不变。I2/SurfaceContract原discretize的几何first-free不等同真实Minecraft空气或实体面，max sentinel、无solid、缺bed不能伪造通行。
- 2seed原32×32真H0共2048列，1800 GOLD/908 seed42两中介候选合计2708路径，1354实际D8对角边。GOLD D8对角900、cardinal0、无receiver124；42 对角454、cardinal445、无receiver125；后者含原真实局部最低点1，外边未知并非干或封闭。原H6两布局节点全部重读精确，不重造求解器。
- GOLD连续两腿严格1800路径，整数候选严格813/含平987；seed42连续严格882/中间高26；整数严格293/含平609/中间高6。对角边中567至少一条整数两腿严格，787没有整数严格方案。42有两条真实对角边两个中间连续高阻，却在整数化时两条路径都变成非增（至少一平阶），不能掩盖真实连续几何障碍。
- 真实例42(-9290,-6113)→(-9291,-6114)：连续源145.162760，两个中间145.666289/145.556402均更高，目标143.738641；整数first-free146/146/146/144；另42(-9298,-6110)→(-9297,-6111)：源134.718936，中间134.880632/134.873722，目标134.657961；四列first-free皆135。两者都不等于已验证真实MC四面流路。连续脚下几何不通不代表实际水力不通；实际水头和竖向通行仍UNKNOWN。
- 作者真实四模式各40342断言/7非法拒绝；旧495 H6 class全保持，5新增诊断class形成500；原105源、43fixture、456原class锁保持。独立重新编译四模式，3个TSV原字节相同；Fraction路径37912字段、边13540字段、受控60字段精确，另原SurfaceContract受控17例49检查/7拒绝（ea/da），篡改H6输入加LF真实exit1且无输出。控制反例不是天然缺测，真实未发生的路径不冒充实证。
- 主Agent亲看两真实数值图：量化平步掩盖坡面中间障碍，后续游戏水路必须同时保留原连续几何、候选整数边界和真正方块物理通行证据。不替换实际地理route、不发明水量、不执行生产或Minecraft流体。暂无实际自然出口、水头、方块3D通行/垂直通道或真实水量，HOLD。
入口：design/DESIGN.zh-CN.md、experiment/IMPLEMENTATION-EVIDENCE.zh-CN.md、independent/REVIEW.zh-CN.md、root-visual/REVIEW.zh-CN.md、delivery-docs。完整研究源ZIP基于H6；解压根目录Java21执行 bash phase03-h7-face-path-study/experiment/REPLAY-H7.sh。仅新增本目录，回滚弃该目录；正式生产、共享写权、原存档、协议、发布不动。停写交接。

主Agent从完整H6父ZIP（原SHAda76140abf46ac1ae956a824d3b9d5d194fc3fe81d21a008940e8bc2ebf0e49e）新提取实际source-only重播：完整Temurin Java21 clean重编105源43fixture、456原class精确、500唯一运行时，四模式原3 TSV及stdout逐字节，exit0（package-replay.*）。
