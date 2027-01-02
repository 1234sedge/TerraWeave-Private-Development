# H5 独立审查：PASS_FINITE_GEOMETRY_DIAGNOSTIC / HOLD_NO_ACTUAL_WATER
本轮没有新增水文算法、运行游戏、改变真实H0床/水或生产/远端写。原SurfaceDrainage已经具备D8 minimax hypotheticalEscapeY，原BasinStorage已经具备严格单层条件容量。本候选仅使用真实有限裁窗复核两者的拓扑意义；不要把hypothetical escape称真溢流/真实闭合盆地。冻结作者gate SHA2f3b79fd7dd6f29edda0eadfe31d4d53c04259b0ba932170cca15933f199f8b5。

## 独立实际证据
- 原锁105源、43fixtures SHA原样，原456 class逐字节原版，H3父470，作者新2 class独编逐字节，附2独审类，总唯一474 major65。没有新地理核心覆盖或新缓存。
- 两seed各25×25一次真实H0 scope，共1250唯一列，9/17/25六裁窗1990行同一真实H0。旧H3共有1238重复裁窗行逐位与历史实际原高程一致；独立直接从原SurfaceDrainage读真值，对每个已排序唯一高度做独立边缘阈值BFS，不用生产优先队列/D8 minimax实现。D4与D8分别求首可达阈值，1990/1990 D8逐位与原结果相同；E4≥E8≥bed，边缘E=bed，严格上一ULP无法到达、阈值本身及下一ULP可达。740相邻嵌套列双D4/D8不降；额外9→25断言162条均成立，合902条嵌套比较（不计重复模式）。24真实条件BasinStorage level，独立D4/D8 strict/inclusive、weakReach、ring、openFaces、BigDecimal单位面积几何容量逐项精确比对。独立oracle TSV b00d7dc4dc5329d632f27f6b2fbe660f6dfd5a6c39348fa754a2c23bb2d8a781，levels 245146a841b8553db62249ad962bb3d2c9c0fb5569e184ad4ecff62aed4e6851。初独审比较失败因Java/Python hex格式差异（指数+与尾0），保留exit1日志、修正字符串归一；非原核缺陷，随后所有值精确比较。
- 作者附旧legacy11同outer scope子集及旧H3两个观测anchor level；独立从outer真实采样与旧H3 actual-graph 历史真实121列重建阈值与属性（不扩大范围），另两旧anchor从outer原床独立BFS/容量。作者最终4模式独立新编复跑每模式8692检查/20错误输入拒绝，全部exit0；stdout d382329d258be8e2c072ff256ff3f2d92b8aa15bc93abcad3e0f82bf56a8d4f5，2111 node rows、26 basin levels、75真实路径证据行（7路径）与作者原件和四模式逐字节一致，独立36147字段与完整路径邻接/max(E)/唯一性和有限边缘核对。nodes 8bee07ef4750c1a0b6b712fa44c02b5bad085e4318a287f0668bf4ff0149d9dd；paths13229481bfe101a64993bd9195ae994218be99d332c887a866a58a1db460de12；basins bbaf4a67b1cd8905676ffdc295e9f258e031a37d9e870dc38abc51222cd7d2d6。原H0每列水UNKNOWN、declaredEscape为空。
- 额外独立实际原H0受控缺项反例95检查/11拒：42原低点旁实际坐标仅人工设未知bed或空solid，原控只成为OPEN_NEIGHBOR，hypothetical=原床高度，declared为空、BasinStorage UNAVAILABLE_BED无容量；原H0引用及水未动。全sealed假设observe拒绝，错owner身份/seed/dim/rules、未登记grid、非unit pitch拒绝。受控缺项不是自然H0事实。旧原算法阻断缺失内部横纵中介的对角边；实际本轮全部完整，D8对角只非物理体素模型，不能从此推出真实方块流路。

## 真实裁窗反例
1. Gold anchor(20864,-9600)：实际床141.02742738490113，9/17/25三个窗口E4=E8=床值不变，路径5/9/13个点分别到自己的未知边缘，非真实出口认证。原D8路径本身到有限边缘，Gold所有902比较中的451条原阈值不增；扩大窗的边缘最低点实际更低，但同anchor E不降低。
2. 42真实局部低点(-9297,-6114)：床130.6054207019047；9/17/25 E8分别132.041075502793、138.18961641352377、140.2533160845723。旧legacy11为132.55177050483874，4/8邻一致。原D8 downhill route一直终止于同局部低点（length1）；有限逃逸阈值是不同拓扑命题，绝非“肯定闭合湖泊”。
3. 42 25窗 E4=140.71365490436403，比E8高0.46033881979172975，125/625实际列D4/D8不同。原作者E8路径28点，不等“可水流过对角实体方块”。42扩窗9→25的81个共享列中70个E8增幅、72个E4增幅，最大分别8.21224058、8.67257940；外部未知，不再扩大窗也不称最终真实溢流阈值。相同真实内侧D8明确DOWNHILL/LOCAL_NO_DESCENT不受裁窗外边替换影响；边缘route/receiver改变正常。
4. 42固定133.10839161263326在9裁窗因未知边缘OPEN而拒绝；17/25裁窗条件容量精确20.433717076475431895232759416103363037109375000 world³（16格单位面积，仅单层几何，不是已储存或可供天然水）。136.01862699915364在17/25触发SECOND_SINK_OR_NESTED拒绝。25窗E8前1ULP，D4/D8 strict各120格但weakReach119 → nested拒绝；E8本身strict仍120，inclusive连通其他低点210、开放面67 → CORNER_OR_LEVEL_MERGE；下一ULP D8strict331、D4strict120，仍拒绝。不能把210/331或全部低格直接灌成宽湖，也不能以这个阈值作为保证排水的自然溢流头。

## 结论和下一阶段约束
现有本地D8有限escape诊断和严格条件几何容量与独立数学oracle吻合；H5证明有限窗口连通、对角/嵌套/开边等风险，未验证实际外部接续、地下水、真实闭合程度、源供给与库存。保留UNKNOWN水、head和材料。无需复制现有minimax/BasinStorage算法或新增物理参数；未来真河湖接入须获得实际跨区域owner、公平边界外部路径和真实供水证据；真实Minecraft方块层的对角连通/真实水体、侵蚀、存档与性能另行实证。HOLD产品，停写。
