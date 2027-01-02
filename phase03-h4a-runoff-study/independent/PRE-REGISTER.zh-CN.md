# H4a 独立科学与算术验收预登记
只做明确假设的月度径流外部参考/单位桥，不校准游戏实际水源、重新求气候或修改H3。官方Copernicus ERA5-Land monthly means of daily means (MODA) 积累m水当量/day，真实Gregorian月日数（闰年/世纪）；hour of day、逐时积累、月总、kg/m²/day、mm/day或未知字段均不可隐式接受为m/day。surface runoff param8才是外部地表净源；total runoff205=surface+subsurface，后者param9不能当目前地表源；降雨雪融蒸发已被陆面径流过程处理，不能在H3再次扣蒸发；e182负为蒸发、正为凝结，不能abs或重记。无真实观测/读数，不凭地区标签给数字。
- 明确物理长度L(m/block)、水平面积A(m²)、覆盖格数/目标映射假设和时间：V_m³=sro_m/day×实际日数×A；V_block³=V_m³/L³，Q=256×V_block³。若每格A=L²并同假设水深，Q=256×rate×days/L。L/面积/源缺失则UNKNOWN/HOLD，不能默认1m或0。外部ERA格栅和MC格栅非天然一一对应，不把0.1度当固定m、不把ERA数据当游戏实际水源。
- 独立Fraction算整月、闰年、单位、正零/非有限/负输入、非整除尺度和极值；跨相邻月严格floor整数并携余数[0,1), 防重复/过期/乱序、跨来源/owner/scale/grid/单位混用；missing不得推进时间或标为0。如纯视图无持久化，清晰区分单scope试验幂等与真实全局耐久。
- H3原积分供+loss，若供给是独立净sro，loss必须明确不重复扣原陆面蒸散而非实际无损失；只有已知的独立假设或显式0诊断。所有终端pending，不承诺实际水头/出流/库存。合法实际ERA数据需精确原文件SHA、数据集版本、product_type、变量/单位、时间戳、格点、缺值掩膜和许可/引用；账户不可达则DATA_HOLD，不造三地区数值。

最终实现范围（作者先行冻结）：纯单月转换，仅显式1/22 m/block固定敏感尺度，无跨月carry、无H3.route、无持久transaction。不将每格余数投入其他格，不消耗余数；同月重放诊断相同而非真实幂等记账。对闰年、整月、非整除尺度、正零/missing/极值/重复/身份/单位验收。跨月累计差异为明确未解决事实，不能冒充支持；后续需要跨期真实流水时再设计 owner/残余保存/结算。实际数据访问官方CDS登录/接受条款要求，当前无实际ERA源读数。
