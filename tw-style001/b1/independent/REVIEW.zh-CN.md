# STYLE-001 B1｜独立复测回执
**PASS（仅配置合同＋已存在H0映射诊断研究），正式项目仍 HOLD。** 用户批准的B1有实际代码和样本，不是完整西欧生成预设；真实融合、真实自然地表水/气候、生态、材质、Minecraft/FULL、可玩版本、存档迁移及发布皆未验证。评审未修改任何作者源、旧源、原fixture或远端。

## 1. 最终冻结身份
实际独立以Java21 --release 21从作者三个源重新编译，退出0，14/14 class与作者最终classes逐字节相同，清单 SHA256 ed9f1e39c02be22f2519a246f1a3f667e3ec74da6ce2886ddcdda280236f113d。
- StyleConfigExperiment.java 014ef57de987cd05588a7df51edbdfc5eb93701fc5a167495984586b1a62d446
- StyleConfigActualGate.java 14cc5250fbc8115a737aa3a17ce8cd4e4edde21233904bf3a2ae5f4abf016d31
- StyleConfigPerformanceProbe.java 7a6f635280efa50c778d5a4423494b78fb336614886f1692e7fc7b326b593ae3

候选classpath只包括独立候选class、原pilot锁，命名空间tw.style.experiment隔离。不改变地质、H0、其他核心源和原WorldKey。

## 2. 配置合同及来源实测

独立 StyleIndependentProbe 4模式（-ea/-da、正反序）分别实际159案例、3525检查、324真实列，全部exit0，stdout SHA256 a01843fb00502c578669c394f29602295e99ae043fe5bb5194849d32bbfabe19，四模式逐字节一致。包括从设计规范独立编码definition和canonical内容，再算SHA256，不调用作者canonical计算辅助函数。各有效实际Mapping upper与独立有理数结果逐位一致，rule串含相同digest，零归一/排列同义同digest，另验证不同定义但恰好同数值upper=292仍有不同digest与新owner，禁止交叉使用prior。17个PLAN定义每项均经过产品路径、测试主ID及零强度拒绝；TEST/未知/非法字段、ASCII/LF、格式、版本、重复ID（含primary与0）、负值/溢出/非规范小数、多余字段、null、超长等实际拒绝。不支持任何真实风格，产品解析没有返回测试有效配置。测试catalog不可修改，Effective与LegacyProof构造私有。 

独立扫描45,045有效TEST_ONLY权重组合（所有单一灵感0..1000、按固定步长两灵感覆盖饱和预算区），全接受且有效upper逐位符合独立公式，无错误；零归一和合法端点试验另测。此为数学配置夹具，不能证明真实区域融合。未枚举每个双权重排列全笛卡尔积。

旧身份校验只表示冻结研究：MacroPrior公record必须含实际MacroGrid4.Sample；后者构造私有，正常API由真实TectonicContext生成，MacroPrior核source.world/绝对坐标/版本/阶段。verifyLegacy核两批准seed、完全profile、原Mapping revision、固定真实anchor mode/raw bit。错误seed、身份/维度/rules、点位、映射、外部profile、新candidate owner，null及无证据均拒绝或HOLD。LegacyProof可按值相同profile复用，任意合法调用者也可采固定锚取得它；不是实际旧存档存在证明、独立外部排他授权或反射恶意代码的安全边界。公开枚举LEGACY_VERIFIED_RESEARCH已限定，禁止未来复用作为Minecraft世界存档迁移准入。

## 3. 实际几何与数值反证
独立前置登记真实9×9窗4组（两个种子，非作者17×17，坐标选自冻结源不是候选选美），每组81列，从真实原WorldKey source和新digest绑定WorldKey各自实际采样，macro原始数值逐位相同、新旧世界规则归属不同；保留同owner诊断路线对照，真实候选Mapping调用与独立高部公式相符，绝不混用旧prior给新profile。还执行解析出的legacy TEST定义自身的diagnosticMapping和绑定新profile Mapping实际对照，均与旧legacy数值逐位相同；旧诊断revision原样、新绑定revision不同。试验同数值不同配置owner、错误Mapping revision、旧新prior互用明确拒绝。冷采样、暖Session正反序、独立线程两配置同时采样、重叠子窗结果逐位一致。全324列水UNKNOWN、无水头，海基准63两侧符号不变，旧默认低部不变、上部敏感性单调压缩。

独立Decimal90从实际十六进制数值及冻结原始记录重算Mapping，不以作者实现作为数学oracle；243原历史H0记录及额外独立42 native prior锚与历史原位相同。324列=162高部变化、162低部精确原样。H0最大绝对误差3.790e−14格，差分最大误差6.497e−14格；无人为裁剪或将水状态替换。实际结果：
|真实样区|宏观raw范围|候选280与原304的高度差|
|---|---|---|
|Gold高部|383.693..385.628|−18.441..−18.256格|
|Gold低部|66.748..66.877|0|
|42高部（原真实native锚12288,-10752）|337.177..338.153|−13.919..−13.826格|
|42低部（原火山细窗子集）|8.092..29.150|0|

额外独立MathMapping包级合成数值54,932检查，原304、诊断280区间单调、低部精确、界限/海基准非变、真实C1 join数值两边导数、ULP邻域，均通过。全程只验证已有映射核，不是新山脉形成或真实地貌风格。

作者正式门的解析DEFAULT路径已核实调用def.diagnosticMapping，不以旧legacyMapping替代。独立重演作者StyleConfigActualGate，实际1156列/19070检查/71非法拒绝，stdout及TSV与作者原字节一致，TSV SHA58990c08c62cdb094e4679929f976f34309f42b732bd79bccfc19d1a80d59f01。候选参数是否真正作用，不只标签变化；但高部下降绝不等同改善西欧美学、峰脚/水文/气候共同改变，真实域B2待批。

## 4. 旧证据及性能
独立原InitialSurfaceH0Gate实际重跑，22915列/348670检查/24拒绝exit0；旧TSV重新输出ef5d8c9840eb1bdf06a0b8fb821153eb4be58afae17cfd4d6061c2cf28dbe650与冻结旧原字节一致。WorldKeyContract在独立最终candidate classpath执行26检查，原stdout完全一致；首次测试漏命令参数失败证据保留，补正调用后PASS，非候选源码问题。重新读取604冻结核心源/fixture/class、OB1/2四源/21旧class及8旧输出，OB3原class清单12项，OB4原38class SHA均通过；并核最终作者源hash保持。此轮没有重复完整47+28地理全门、OB1–4真实原入口四模式或游戏测试，锁和定向回归不能代替它们。

性能只读取本轮作者一次单金种、289列成对测量（legacy先309.81ms、candidate后50.73ms，线程CPU/分配字节同时记录），作者明确顺序/JIT混淆。**相对性能结论UNVERIFIED**，不声称加速83%或不存在退化，不重复额外性能轮，不从H0估算FULL/MSPT。

## 5. 结论与限制
配置的实际效果已经验证，首个西欧预设和第二真实灵感均未实现；TEST_ONLY数学合成与单真实地形映射敏感性既非真实气候/水文/生态，也不应据此给整体美观分。保持以前已批准的B1原锁和旧策略，只采用现有核，不添加第二套算法。已完成独立审查，后续地理或风格B2需负责人独立授权。根Agent负责汇总，非我自行发布。
