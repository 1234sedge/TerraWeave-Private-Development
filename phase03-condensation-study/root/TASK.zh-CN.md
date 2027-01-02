# S2b3d.2a-OB2｜暖相凝结研究冻结简报（隔离、HOLD）

负责人 2027-01-02 11:30选择继续底层地理研发。OB1上一轮固定已通过独立研究，OB2仅对一个已获合法owner的有限气柱施加显式冷却参考焓冲量，解暖相液水—汽—温度平衡，冻结其他模块。不改生产源码、现有源锁、压缩包、正式协议、主线或存档；不接入游戏，不给自然降水/湿度。科学研究隔离试验非正式模组。

## 影响地图和科学边界
复用 `LocalThermalPilot` canonical 1m/16步真实H0结果或 `OpenBoundaryExperiment` 自己Scope发放的合法接受态（不可伪造token，不接被拒结果）。低层干气D、不分相总水W原样，液相悬浮受气柱支持，固定上层和地表/H0水UNKNOWN；外界Q≥0 J/m²表示一次参考焓移除，而非真实时间步或气象通量。参考焓目标 H*=H0−Q；不添加重复潜热。
原Profile cp_d/cp_v/cp_liquid、L_ref、g、p_top 与原沉淀/实际源未改。v(T)=min(W,原WarmSaturationCapacity在T,p_s,D计算的液水参考饱和汽容量)，l=W−v；H_eq=(D cp_d+v cp_v+l cp_liquid)(T−Tref)+Lref v。温度变化改变容量，从而改变相态；必须联合解，而非把初始过饱和差直接当雨。暖域严格正温、上限35°C，有界二分/解析未饱和路径，边界不确定或不表示拒绝，不从域外夹零、不虚构冰。p_s作为保守参考容量；不宣实际垂直饱和或全大气总能量。

## 目标验收
真实canonical两个地点（相距1024格的独立柱）与合法OB1输入；零Q逐位、少冷却无凝结、足量冷却有液水、不同初湿度差异、all-vapor试算<0但暖解存在、超出暖域拒绝、入口/owner无效、NaN/极值/数值边界、相平衡及焓余额。独立Decimal高精度oracle、重复/顺序一致。源锁604项再哈希，OB1 SHA024a9558…保持。只复用已验证父类与OB1，不重复跑无关全量；未执行的正式全量Minecraft/性能明确NOT_RUN。

## 一手依据
- ECMWF Malardel, Physics/Dynamics Coupling (2011), 可逆相变及多相系统焓、无降水条件，迭代求温度与饱和量。https://www.ecmwf.int/sites/default/files/elibrary/2011/10947-physicsdynamics-coupling.pdf
- ECMWF IFS CY47R3 Part IV §12，饱和调整与焓守恒。https://www.ecmwf.int/sites/default/files/elibrary/2021/81271-ifs-documentation-cy47r3-part-iv-physical-processes_1.pdf
- DWD ICON 2025 tutorial，饱和调整的液滴凝结/蒸发用途。https://www.dwd.de/EN/ourservices/nwp_icon_tutorial/pdf_volume/icon_tutorial2025_en.pdf
- A Numerical Analysis of Six Physics-Dynamics Coupling Schemes (2021), DOI 10.1029/2020MS002377；水和能量守恒与饱和调整在强对流中的限制。https://agupubs.onlinelibrary.wiley.com/doi/full/10.1029/2020MS002377
不复制真实地球参数，不在此受控实验中实现自然输运、压缩功、动/位能或降水。严格区分有限条件相平衡与真实天气。
