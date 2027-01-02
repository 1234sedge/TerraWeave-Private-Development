# I2 / Q6 前置独立验收预登记
已有 SurfaceContractGate（量化包括每整数及±ULP，负Y、空柱、上界哨兵、未知水、薄水、错误完整身份），InitialSurfaceH0Gate（22915实际列），I1真实双seed1416列并列诊断；不重复物理或已有整套测试。新增独审只检查整区块绝对地址，以及有限批次中H0→原WholeBlocks查询合同，不宣称实际支持Minecraft高度图、BlockState、存档或水头。
- 绝对整坐标由16*chunk+local，经long运算后按既有[-30000000,+30000000]验证；负坐标欧几里得余数、不截断。局部坐标严格0≤x,z≤15。完整区块必须256唯一位置且整个范围有效；±坐标极限整块、半越界、乘法溢出、未登记/超预算、同区块与多区块同列重复请求。正/负0切面与x/z轴翻转，独立批和邻接全区块边不要求高度相等（相邻世界列不同），而同一个绝对列来自不同查询批必须相同；无虚构共享区块列。
- BigDecimal(double)精确CEILING、候选最高solid=boundary−1，min boundary空、max exclusive哨兵不是实际空气。实际候选列需保留原H0和真实world/profile/revision/column，UNKNOWN水/材料不得变干/水填充或方块。未知bed不返回0，海基准只是参考，允许已知H0低于sea。
- 实际两seed整区块（按设计冻结窗口），独立查询同一组原生H0；正/反顺序/缓存冷暖/并发互不污染，跨seed、同seed异identity/dim/rules、epoch/datum/producer拒绝。候选若接受public任意water/height/WholeBlocks为真实authority，拒绝。仅实际已冻结运行版本可PASS；Minecraft生产接入仍UNVERIFIED/HOLD。

设计冻结实际窗口：Gold chunk=(511/512,−705/−704)，42=(−1441/−1440,−673/−672)，reference/B2b 2×2每个=4096真实列。两既有正锚(8192,−11264)/(−23040,−10752)。负Y真实42(−9168,−6244)与min0不兼容对照。仅在同真实坐标的不同查询比对，不要求实际相邻两个列高度相同。
