# M1 地表材料权威（当前冻结源码只读验收通过，材料系统 HOLD）

固定父 I2 5be865a153ef724e06a98d506b1e24d9dd133af9、I1 0e7acbb530d4102c65185b630bf831b83cbb445f、原源码锁 b3c5746e9daf638477f574adb5dcfb7061bca40cd898fdd0b5400922299b69c3。没有增加生产算法、岩性分类或默认方块。冻结源可供核验的当前字段只是板块/地壳、名义厚度密度、沉降形态、火山高程。不是岩性、矿物、真实库存、实际生物群系或颜色权威。

三子Agent实际独立审计：12真实owner列（6固有位置×2规则，2种子），4种模式各4389检查（4096既有I2 fixture格式、293其他检查）及30拒绝；独立4模式各237/48，12×51=612字段准确相等；受控增加换行篡改I2 fixture实际退出1、无诊断输出。489 I2父class原样，新增2诊断类。旧105源43fixtures锁原样。真实4非对齐双轴采样 raw≠grid，另设计单轴邻点控制；不把raw代理替代public Grid4/H0数据源。地质、火山、负Y均未自动变成实际材料或水。八项实际材料和水UNKNOWN。独立裁决 PASS_READ_ONLY_AUTHORITY_AUDIT / HOLD_NO_MATERIAL_AUTHORITY。

## 文件入口
- design/DESIGN.zh-CN.md：真实调用链及材料来源缺口。
- experiment/IMPLEMENTATION-EVIDENCE.zh-CN.md：真实代码门、候选诊断TSV与限制。
- independent/REVIEW.zh-CN.md：独审及反例；FILES.sha256锁定精简独审资料。
- REPLAY-M1.sh：完整I2+M1交付根目录运行；Java21 + Python3，从I1锁重新构建唯一491 class并回放四种M1输出（不重复运行I2完整测试）。GitHub checkout中先依I2入口解压 I2 canonical TSV，再运行。
- 四份相同TSV仅保留 canonical，蓄意错误fixture是原I2 canonical追加一个 LF，生成过程与失败日志可复验；不重复上传1.76MB错误副本。

## 接力边界
电脑Q5b先解决实际FULL顺序/时点差异；Q6优先验证真实Minecraft原版材料、矿物、洞穴、地物等生成机制与新几何适配是否能正确共存。保留机制，不承诺改地形后资源分布完全逐位相等。正式自定义岩性/土壤/垂向层/库存必须有实际来源和独立授权，不能从形态代理推断，暂不实现。停止新增假设性地质机制，等待实际运行接口证据。未修改共享源码、主线或存档。仅隔离诊断归档，回滚为不采用M1。
