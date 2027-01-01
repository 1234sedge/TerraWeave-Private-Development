# S2b3c.1 空气参考面研究合同
本次解决的是取空气数据的位置权威，不是空气状态本身。H0是实体床/候选面，海平面是同世界的坐标基准；均不能单独证明实际海况、干地或近地空气采样面。
 
## 有限一次所有权
`AirReferenceScope.sample` 接完整既有InitialSurfaceH0.Mapping和有限绝对世界Column名单，复用既有SurfaceContract.samplePriors、InitialSurfaceH0.generate，每个获准坐标一次，保留真实不可变Sample；拒重列、空/超预算和错源。未决H0不补零。它是独立研究的局部活期，不是全局cache、湿度模型、地质算法或持久快照。真实后续联合阶段应让其成为已有H0采样消费范围的同批所有者，或建立经过验收的同源接入，不在已采地理数据之外反复另取一套数据。
 
旧 `MarinePotential.Result` 保留完整revision和有限网格，但不携带实际H0对象所有权，因此不能直接将公有Cell或任意离散Result转为空气权威。新 `marine` 只从scope实际337来源的宽49、细289、真原地质5及同一完整WorldKey/CandidateRevision调用旧qualifyRoot/analyze，私构证据绑定此scope实例。不存在接受外部ModelRoot、Result、Cell、BedCandidate的授权入口。完整证据仅当17×17、pitch1、289访问及289同根SEA_CONNECTED_POTENTIAL、外界OPEN_UNKNOWN全满足。预算128仍有真实几何路径，却不达本次完整注册空气引用门；全部289保持未决。本次资格不是全海范围、水量、实际海域或连续跨区证明。主验证只调用一次完整根证明供289格×4场景使用；128对照和−104 datum为独立受控真实重算，不是每列重复资格计算。
 
`reference` 需完整期望revision、本scope已登记列、显式Scenario和可选同scope证据。即使值、种子、坐标、producerVersion、epoch全部相等，另一scope的证据仍拒；对宽粗格、风父中心、区域外、薄水、不具证明或未知床，不给条件面。只有真正位于完整发证289内、实际H0床低于条件头且整层开口的格，输出CONDITIONAL_MARINE_HEAD；实际WaterState仍然UNKNOWN，无实际头/空气面/空气样本。派生Reference仅保自身不可变Sample和已签发条件root key/head/场景值，不保留整个MarineEvidence/Scope图，亦不能作为另格授权。此接口不允许公有Cell, RootKey, BedCandidate自证。
 
## 单位与条件样本
研究场景显式版本，不确定最终尺度。scale为有效米/world块，offset为正有效物理米，必须正有限正规binary64。Y为绝对世界块坐标，与X/Z既有model×2转换无关；将海床误当成空气将带来巨大负等效高度，禁止。条件面=head=profile所声明海面；候选样本Y=head+offset/scale。只有获准条件面才计算，普通未决点不猜坐标。声明上界maxYExclusive不可作为内部样本，越界、无正可表示位移、不有限或位移分辨率太差都明确拒绝。1e−9是纯研究数值分辨率门，比较Y的一ULP与理论位移并查实际表示的物理offset回代，不声称有纳米或真实气象精度。四个预注册案例scale1、12、16、22时头63、offset2m样本65、63.166666666666664、63.125、63.09090909090909，实际头未知。真实−104 datum根head−41保持2m显式偏移、无全局海拔零钳制；不是第二海洋世界。温度、气压、真实空气层/位置、q/RH、总水汽不在新类中计算或构造；无新增湿源/蒸发、潜热、相变或雨量。
 
真实seed42三边缘值61.138/62.997/64.963表明薄面不能由连续低床推海，均未决。实际已见冻结坐标中未发现H0正好等于profile最底整数的真实NO_SOLID值，不伪造这一事实；新门用真已知prior窄profile造成合法UNREPRESENTABLE空床来验证未决，并独立使用既有公开BedCandidate/WaterCandidate测试纯合成NO_SOLID状态（不是实际H0）。编译型反例确认不能向Scope注入该公开床记录或裸MarinePotential.Cell，也不能构造私有证据。最终实际NO_SOLID发证仍无实证，不把合成当实际生成结果。
