# H6｜真实H0跨tile有限水文几何拼合（研究HOLD）
固定原地理父6618dd4fe242617b7a76853925d4ec779fb42d2c，锁b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3；H5归档1958d64207567659c85813c53793798a18dcb914，H4a父15e8ea4773bfa2213c321e20154619e7d37b3770。仅新增隔离研究原型，不改旧地理算法、不修改Minecraft或正式存档。
- 原AirReferenceScope按同mapping/revision/绝对坐标独立采样tile，私有owner发行句柄，严格完整覆盖、拒绝错误tile与跨owner。去除内部人工裁边，只把真正有限总域外128个方向面声明OPEN_UNKNOWN；用原SurfaceDrainage.analyze进行一次完整域求解，未复制水文算法或新增水量。
- GOLD、42两个32×32真实区域共2048唯一列，4×16²及2×16×32两布局，4096 joined列次。作者四模式各26366检查/37拒绝；独立基线10250断言、候选四模式各20512/78、每模式45056字段/分区94208独立字段、Fraction坡度和阈值BFS 12288数学字段精确，独编作者输出逐位。旧H4a 488 class全保持，新增7研究类=495；原105源、43fixture、456class锁真。
- 每个种子四块布局原内部假OPEN116格，去128个旧方向裁面、64个唯一内部cardinal共享几何面；两条带原内部假OPEN60格，去64方向裁面、32共享面。完整域内部总cardinal1984，外128，不认定为水量交易。GOLD四块/条带跨tile接收者59/30，42为27/9；42原有限escape120列因切界不同而更正，GOLD零变化。完整域候选与直取原整域逐节点相等：原地形bed、route、receiver、rank、hypotheticalEscape、declaredEscape与UNKNOWN水均一致，不改高度。
- H5旧25窗1250实际床逐位、严格内部1058路由保持，两个固定区域25→32有限E等值（不宣称任意外域）；实际新样本无plateau正例或真实缺bed，UNVERIFIED，不削弱原测试。旧独审测试对象equals误用初失败保留，非原核心缺陷。
- 主Agent亲看图：十字形计算裁边不应作为排水口，真实几何跨缝接收者在拼合后回归原完整域。仍不表示D8对角为真实Minecraft四面流路，不表示天然盆地真实出海、实际供水/水头/侵蚀或跨域物料事务。真实自然数据仍H4a DATA_HOLD。
入口：design/DESIGN.zh-CN.md、experiment/IMPLEMENTATION-EVIDENCE.zh-CN.md、independent/REVIEW.zh-CN.md、root-visual/REVIEW.zh-CN.md、delivery-docs。完整研究源ZIP基于H4a父包；解压根目录Java21运行 bash phase03-h6-join-study/experiment/REPLAY-H6.sh。正式生产、共享权限、存档、协议、发布不动；回滚仅弃H6新增目录。停写交接。

主Agent从完整H4a ZIP父（原SHA0086a35e0cee4ebfb8f0b0e10509a5ba592188ab58738678fc13c56d8d5fb30a）新提取目录真实运行source-only REPLAY-H6：Java21 clean重编105源/43fixture、456原class精确、495唯一运行时，四模式实际输出逐字节，旧H5双布局重合检查通过，exit0。package-replay.* 为真实日志。
