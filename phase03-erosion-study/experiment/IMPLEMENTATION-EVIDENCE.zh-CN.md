# E1 一步坡面搬运隔离研究（R1，HOLD）
冻结父：105 Java / 43 fixture / 456 class，旧核心陆面搬运唯一算法 LandResidual；不写旧生产源码。此为两个真实 H0 高程窗口上的明确反事实实验，不是生产侵蚀、天然岩性/土壤/水文、真实物理历时或坡面视觉验收。H0 的实际水仍 UNKNOWN。

## 权威与假设
从 AirReferenceScope 的真实 H0、完整 CandidateRevision 绑定窗口，每个绝对 unit cell 世界面积1，owner=floorDiv(x,z,16)，四邻真实接触面、每共享面一次。明确假设全格陆地、活动库存 H=1 或1/32 world block、mobility=1、alpha=.125、ref=1；非根据海拔判断陆地。人工层底仅为守恒记账 datum。封闭边界纯假设；OPEN/UNKNOWN 一律 HOLD。未知库存不数值化为零。E1 每次同原 H0 建立新试验，禁止把上次投影当源。使用原 LandResidual.step 和完整双边 EpochSettlement.prepare，无新搬运公式、无实际快照发布、无 checkpoint。EpochSettlement 注定拒绝 MODEL_ASSUMED，旧 stock 标签不升级。

## 作者实际结果
每个 -ea/-da × 原坐标列表/反向列表运行均 exit0，19,028 项断言 / 10 项非法输入拒绝，真实 706 列 + 额外 1 格实际边界反例，四个试验。原 kernel 反序输入、重放、重分区不改变物理库存；跨owner receipt 不重复记账。
|窗口|库存|边|外边|跨owner收据|移动world³|Δ总库存|P95坡度|>40°边|边坡度变大|
|---|---:|---:|---:|---:|---:|---:|---|---|---:|
|Gold 9×9|81|144|36|18|10.756839457640|exact0|43.169979→41.889018|20→14|60|
|Gold 9×9 薄层|2.53125|144|36|18|2.5|exact0|43.169979→42.743179|20→19|56|
|42 25×25|625|1200|100|50|123.675746438800|exact0|68.995510→65.957267|375→337|269|
|42 25×25 薄层|19.53125|1200|100|50|18.839960519251|exact0|68.995510→68.936399|375→367|194|

标准情形最大连续顶面绝对变化 .253837873261/.956664299479，65/625 列变化，floor、ceil 均3/88列投影变化，仅研究高程投影，不是真实方块生成。局部确实存在坡度增大，不能用P95下降宣称真实美观改善。薄层逐供体精确≤开启库存。稳定性高alpha失败，零alpha/mobility/stock无转移，未知库存不能计量，开放/未知边界未封闭；重复、缺失区域packet及过期快照拒绝，缺共享面拒绝；真实 origin water 仍未知。没有自然未知 H0 无固体案例实证；无持续地质或水蚀、开放边界通量、实际土壤库存、Minecraft FULL、NBT、实际性能/美学门禁。

## 返修、保留失败
独审初版真实 Gold (20466,9200) 1格判定反例：double H=top−(-64) 舍入后 exact datum=-64.000000000000014… 越界；旧 adapter 不慎通过。保存 failed-datum-v1，R1 使用 new BigDecimal(top).subtract(new BigDecimal(H)) 精确底界，终态 exact surface numerator 也过 profile 界。实际 rounded(H) 拒绝、nextDown(H) 合法。原 LandResidual 不改。安全场景ID限定 ASCII，producer/profile 采用长度前缀。
作者初版 gate（failed-author-initial）要求报告用 double netVolume 必须=0，真实 Gold薄层报告 -3.469446951953614e-18，而逐腿 BigDecimal、全部精确库存和 exact net=0。inspect.stderr 保留直接诊断；最终把*仅 double 报告检查*容差定义 1e-12，精确断言不变。未更改核心算法。

## 实际命令/证据
Java21 javac --release 21 -cp pilot-root/clean/classes -d <new> src/tw/experiment/*.java exit0，原父456 class全部逐字节，新增8，唯一 runtime 464。
java -ea/-da -XX:-UsePerfData -XX:ActiveProcessorCount=2 -Xmx512m -cp <runtime> tw.experiment.E1SlopeTransportActualGate false/true <TSV>，四次 exit0。四个stdout一致 SHA89f51c1a894eeea60afbd6083802bf96d84ea9ab162fed8a0f358d0e89155719；四个TSV一致 SHA1a3cde30466e6fbe0671b702f38faf0f91541e1bace81ecaec64c85c7a91d459。
java -ea ... -cp <runtime> tw.land.LandCouplingRisk exit0，146断言，旧stdout逐字节同 SHA33439c28ddd7d4157b32835cdb027dbed62c93c4aeb135d4633bdf3cec01e7f7。
python3 tw-style001/b1/experiment/verify-parent.py exit0，105/43/456锁与OB1-4源/旧stdout锁均核对通过。REPLAY-E1.sh 为另一次独立源码重建说明，未运行该脚本本身，实际本地上述分步命令已执行。全部日志在 final/。
源码 SHA：adapter 5d897b755967eb0557d26085f20519997aa5df22ada90cb425487c928c4a9da7；gate16d1b286efb1f6dd553c8bb352dd0e0497d18296d54d7e318543d1923e14f918。回滚：不采用 E1 隔离 adapter/测试，原父不变。独立审查由另 Agent 负责，作者不得放行，始终 HOLD/NOT-INSTALL。
