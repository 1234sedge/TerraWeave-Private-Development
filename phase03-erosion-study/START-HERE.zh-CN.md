# E1-R1｜真实初始坡面物料搬运（PASS_MODEL_ASSUMED_PROVISIONAL_HOLD）

固定核心父6618dd4fe242617b7a76853925d4ec779fb42d2c，H4负证据父727f9cb0c9504f34eb5f74cfae42cd23ba62a0c2。原456核心类全部逐位不变；新隔离桥接复用原LandResidual和EpochSettlement，不复制侵蚀算法，不修改H0或生产存档。所有试验采用显式MODEL_ASSUMED土地与移动材料厚度、人工封界和无量纲一步，原水UNKNOWN，不代表实际岩性/土壤、自然侵蚀、水蚀或真实地质年代/游戏方块。真实EpochSettlement拒绝发布。

- 作者706真实列/4场景，4模式每19,028检查/10非法，新增8类、唯一464runtime；旧LandCoupling146检查逐位。独审4模式各82,838检查/108非法，22条件诊断、8开放界HOLD、5未知、9失败、66原epoch拒绝、8并发。3296移动边逐bit同原核，所有真实父锁不变，旧并发CAS实际一胜一拒（不以不同获胜顺序冒称字节相同）。
- Gold81格：移动10.75683946格³，18跨区域收据，65列连续地形变化；42的625格：123.67574644格³、50跨owner、625列变化。假设库存精确守恒，无原始基岩移除，不越界。不宣称天然沉积。标准情景坡度P95 Gold43.17→41.89、42 68.996→65.957；局部60/269条边反增坡，不能声称普遍美观提升。
- 独审真实反例：真实Gold(20466,9200)浮点rounded(top−min)会使精确基岩低于datum约1.42e−14格，初候选错误接受。R1改为exact BigDecimal底界比较和结果datum检查；实际圆整厚度拒绝、nextDown合法、原错误保留。作者测试首次错误要求double报告净值0；纠正仅报告容差，精确库存与signedVolume=0、CFL≤.5不放宽。
- 根Agent亲看实际706列初始/搬运后条件高程图（root-visual/E1-真实地形坡面搬运示意.png）：真实地形洼地/坡面有局部降低和堆积，最大约0.957格，Gold主要边界效应。不是已实现自然风貌或水蚀，不给总分。

阅读 design/DESIGN.zh-CN.md、experiment/IMPLEMENTATION-EVIDENCE.zh-CN.md、independent/REVIEW.zh-CN.md，`bash phase03-erosion-study/experiment/REPLAY-E1.sh` 原核心及新研究真实复现；包装脚本语法检查、各组成命令实际执行。私有包含原完整源码/fixture、实际新代码/结果/真实失败及复测，GitHub仅增量，不复制旧大输出/编译缓存。回滚仅弃隔离候选，旧H0、源锁、真实存档原样。后续优先统一地理接口和实际Minecraft可玩切片，任何真实水/土/材料授权、正式发布独立门仍HOLD。
