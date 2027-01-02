# S2b3d.2a 后续 OB1 开域热力研究 | 任务冻结简报

状态：隔离探索，生产/正式气候 HOLD。用户 2027-01-02 10:53:52 UTC+08 选择继续地理引擎底层研发，推荐研究开放边界与水汽守恒。既有授权仅限本手机研究候选，未授权全局气候、修改世界尺度、主工程或实际存档。此次不修改既有源码、锁或任何正式协议。

## 目标和入口
- 直接消费既有 `LocalThermalPilot` 的 canonical 1m²、16步、实际H0权威结果；高低点是相隔1024格的两个独立柱，禁止将其假称相邻面。
- 湿空气一次开边界混合：显式进口质量、质量比湿、温度；显式出口质量，出口使用旧低层温度与组分。先冻结旧库存，出口不可越界、不可借用进口；保留原上层与地表。干气、水汽、参考焓独立账与质量导出的压力；同温同组分等量进出及纯出口为退化对照。
- 超饱和、缺边界、越界与不可表示输入不得夹断，不虚构凝结、降雨、自然风场；条件结果只叫 OPEN_BOUNDARY 实验，未获得生产权威。固定参考焓模型没有机械能/位能/真实输运动力闭合，不称完整能量守恒或真实天气。
- 研究效率：同候选复用冻结已核验的父classes，单次编译隔离原型；独立审查实际构造反例；不重建已有43 fixture/旧105源，不伪称旧测试新跑。父原门定向重放，原47+28是历史证据。

## 基线与影响范围
- 父锁 `b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3`；105 source、43 fixture、456 classes共604项全部对已保存清单逐字节核对。父 LocalThermalPilot.java `813049882fb22fe20448d4f55678942737db99c6d9873686fa6e480b51136625`。当前父定向真实回归输出SHA `7d403b9880b43856f3a775f3adb1c4a978b9ee93eaaf7bc5ec023eded46d819b`，1752 checks、13 rejects，退出0，与旧证据相同。
- 仅允许新建 `phase03-open-study/{design.md,experiment/,review/,root/}`；不改`pilot-root/payload`、基线classes、正式协议，禁止推送主线。没有生产接口变化、合并或发布。研究成果可独立回滚/删除而不影响父版本。
- 方案设计、唯一实验实现、独立反例复测分别由三名子Agent承担。复测不接受作者自证，记录命令、真实结果、候选hash、未验事项。

## 一手依据
- ECMWF Bechtold (2015) Atmospheric Thermodynamics：湿空气比湿由蒸汽质量占湿空气质量定义，焓、混合与饱和关系。https://www.ecmwf.int/sites/default/files/elibrary/2015/16954-atmospheric-thermodynamics.pdf
- ECMWF Malardel 等 (2019) TM849：开放水质量改变总空气质量，必须区别干空气质量与总质量。https://www.ecmwf.int/en/elibrary/81081-dry-mass-versus-total-mass-conservation-ifs
- NCAR CAM6 Dynamics scientific guide：质量坐标、静力相关地表压力；全系统能量还包括位能和动能，不能将本试验参考焓等同全能量。https://acomstaff.acom.ucar.edu/tilmes/CAM_docs/doc/build/html/cam6_scientific_guide/chapter3.html
- WRF advection 官方文档：守恒、正定输运的工程原则；本轮不直接引入其全球/网格动力模型。https://www2.mmm.ucar.edu/wrf/users/wrf_users_guide/build/html/dynamics/advection.html
