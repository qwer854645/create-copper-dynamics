# 流体代码来源深入检查与直接调用清理

日期：2026-11-30。前序相似性报告固定的两个上游提交继续作为对照。本轮没有确认抄袭事实，也不能承诺无人会提出相似性争议。

## 来源复核

- CCD `SmartFaucetBlock` 与 `FluidArmAccessor` 首次加入于 e7a518b（2026-11-17）。GitHub 路径历史显示，外部 SmartFaucetBlock 当前路径最早提交为 2ac74a5c（2026-07-02），ArmBlockEntityAccessor 为 99bd66d3（2026-03-31）。外部文件早于 CCD，时间线不能用于证明 CCD 独立创作。没有更早的完整开发记录来证明短类的创作过程。
- `SmartFaucetBlock` 只有 NeoForge 要求的 codec、构造和 Create 方块实体类型选择，业务逻辑在 CCD 实体中。保留标准实现，未为降低分数重排或改名；添加职责说明。相同功能名称与 API 模板仍会产生相似代码。
- Create 原生 ArmBlockEntity 字段声明顺序为 inputs、outputs、interactionPointTag，随后有 updateInteractionPoints。原生字段是包私有，CCD Accessor 用于保留原生调度和动画。两边访问集合不完全相同；仅访问声明与顺序不足以判断源码来源。原生开发分支源码仅作字段佐证，不冒充精确 6.0.10 版本取证。
- 本地 Minecraft 1.21.1 合并源码 `WaterFluid.Flowing` 中的 createFluidStateDefinition、getAmount、isSource 与此前命中模板相同，可解释 SuperLavaFluid 的 66-token 匹配。
- 本地 Minecraft 1.21.1 `HorizontalDirectionalBlock` 的 rotate/mirror 是水槽匹配片段的原生基线；CCD 水槽因继承原生流体罐体系而自行声明 FACING，无法简单继承该方向方块来删除方法。
- FluidCargo 的 RecordCodecBuilder 与 StreamCodec 是框架序列化模式；CCD 的版本约束、非空校验、防御性复制和相等/哈希逻辑不因模板匹配而成为相同业务实现。

## 实际清理

- 移除 ImproveFluidCompat 中对外部 PackageResources、FluidGhostStacks 的反射；包裹读取仅识别 CCD 数据。
- 移除外部细雪 ID 候选，保留已有 Crafted Beginning 候选与 CCD 自有后备。
- 移除调用外部类的共存测试，移除测试脚本的外部 JAR 安装选项。
- 取消外部混合订单读取后，Improve 理包发现对应模组已加载且订单含非 CCD 密封包裹时拒绝处理，保护不明货载。此保守限制可能阻止 CCD 流体加普通物品的混合订单；仅在该外部模组加载时生效。
- 保留 ModList 加载检测，以及 Improve/Couriers/Phantom 自己包中的兼容入口。这些入口服务于其他模组的 CCD 支持，并不直接调用 Fluid Logistics 类。彻底清零相关名称会损失这些第三方适配，当前没有声称已经做到。

## 范围与后续

本轮只检查 Java 来源疑点和移除指定直接互操作；未比较美术、全部上游历史版本、发行 JAR 反编译或 AST 控制流。社区争议不能当作源码归属证据。若需要进一步增强可追溯性，应保留需求、原生接口资料、首次实现与测试记录，而不是通过修改模板代码掩盖相似性。

## 验证结果

源码扫描未再发现 `com.yision.fluidlogistics` 或 `fluidlogistics:powder_snow`。分别运行隔离测试和保留 Improve 的测试，两轮均完成 246 项，均为前次已有的 4 项 required 失败（手驱泵恢复、创造容器交互、移动后红石、扳手过滤器）；其余测试没有报告失败。编译成功，没有新增失败；不能宣称全量通过。未启动客户端、未打包。
