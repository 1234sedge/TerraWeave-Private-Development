# S2b3c.2｜干态静力参考柱：工程数值合同
本轮只给已签发的条件海根空气参考面之上求一个明确的理想干气柱数学参考，既非实际空气质量/当地温度/地表总压，也非湿空气模型，不确定真实q=0。单层常重力、环境温降6.5K/km（非干绝热率）。参考条件 NASA/NOAA/USAF 1976 U.S. Standard Atmosphere Part 1；T_b=288.15K，p_b=101325Pa，g=9.80665m/s²，R_d=8314.32/28.9644 J/(kg·K)，L=0.0065K/m。采用研究有效米，非经验证的真实几何/位势高度标定。等温只用于独立数学对照，不是第二生产公式。
## 数据权威与状态
- evaluate(owner, complete-revision, absolute-column, exact-scene, private AirReferenceScope.Reference)。owner仅验证现存sample引用身份，不重采、不求源、不持久化新cache；同WorldKey/revision同值但另一真实scope对象拒绝。全部WorldKey、规则、epoch、映射、坐标、场景版本/scale/offset都核对。派生Result私构且只保原Reference与数学值，没发布actual T/p字段。
- 实际水/空气位置与actual温压、湿度、相变、雨、径流均UNKNOWN。无proof/不合格根/不完整budget/普通高低地→UNRESOLVED_SURFACE，条件参考结果为空。不允许H0、裸Bed、ModelRoot、公有数据记录自证。直接传旧WarmSaturation.AssumedParcel的编译类型不兼容；这不是对恶意调用者手动复制数值的安全沙箱，未来接线还必须验证真正实际状态权威。
- z=(absolute sampleY−issued rootHeadY)*scene physical m/world block。原请求offset是独立值，旧1e−9表示误差门仍生效。不得用名义offset替代真实表示z，不乘水平×2，不将海床当空气。仅接受0<z≤11000m；半开world域由原Air验证。
- T=Math.fma(-L,z,T_b)，p=p_b*StrictMath.exp((g/(R_d L))*StrictMath.log1p(-L z/T_b))。在支撑上界附近，以精确binary64源坐标/scale的BigDecimal差积决定域。超上界OUTSIDE_SUPPORTED_HEIGHT，两数值均空。域内近界精确差积一次舍入为求值z，不裁剪超过上界的真实值。极小正z若温或压无法表示出正高度梯度（或中间z非正normal）→NUMERIC_UNREPRESENTABLE，两个温压值均空。不能用零值掩盖未知。
## 守域和相对公式误差的理由
用u=2^-53，正常舍入到最近。z在11km边界附近的减与乘均为normal，二次相对误差≤2u+u²；11000附近的4个连续ULP比此界大（2u×11000≈2.45e−12m，4ULP≈7.28e−12m），故仅此窄带精确binary64差×尺度检查。原未防护真实例Y=0x1.3ea69dc1d1032p8, scale=0x1.58382fa1ae3b2p5，普通算得11000.0而精确差积11000.000000000000287744…，必须拒绝。用new BigDecimal(double)而非valueOf，且不是以请求11000判域。远超界无高精度运算。真实head=0、offset=scale=MIN_NORMAL→Y1、真实正z但普通T/p都舍入基准；新明确未表示。
对正常已接受z（如果比温度舍入阈更小，已被上面的不可表示合同排除），主要中间量normal，T>216.64K，x=Lz/T_b<0.249，|g/(R_d L)·ln(1−x)|<1.51。相对于精确公开常量模型：z最多2u，L与T_b的常量编码各≤u，乘除各≤u，所以x的相对误差小于6u加高阶项。ln(1−x)对x的相对条件数≤1/(1−x)<1.332，StrictMath.log1p规范误差≤1ULP≈2u的相对上限；因此对数相对误差<11u。R_d的两字面编码加除法<3u，g、L编码和两次乘除合计使指数系数相对误差<8u。再乘法，指数相对误差<20u，绝对误差<31u；exp的输入误差传播<32u，StrictMath.exp≤1ULP≈2u，加最后p乘法u，合计保守<64u。T的fused multiply-add只舍入一次，来源T_b的u误差与L*z最大71.5K的<4u、最终舍入u组合后<8u。相对精确binary64常量参考更紧。以上界为工程舍入误差预算，不是正式区间证书、不是物理误差界或真实气象准确度；双口径独立Decimal100实际检验，温8u/压64u不调整。
## 限制
现行研究标准干参考不能给实际空气T/p、湿气状态、暖液态容量/相变、实际海水/蒸发、雨、径流或材料供给。未来同一真实时空与地表边界、真实局地温度/压力边界、成分/质量守恒、虚温与能量预算仍需证据。0高度仅独立数学参照；不允许从未证陆面、真实干盆地低于datum或更高层推出天气。在相邻浮点请求或位置上允许舍入ties，不反向。本轮仅直接并行read-only测，不宣服务端TPS，也未运行Minecraft/NeoForge/FULL或视觉验收。
