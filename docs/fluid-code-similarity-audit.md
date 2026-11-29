# 外部流体模组 Java 相似性初审

日期：2026-11-30。对象为当前 CCD 工作树，不代表已发布 JAR。结论是代码筛查结果，不是来源或版权鉴定。

## 对照版本

- Create: Fluid：adonis-baffin/CreateFluid，提交 `84164c15cb957768be768ab99a5d0e6f0601fcc3`，220 个 Java 文件。
- Fluid Logistics：yision1/CreateFluidLogistics，提交 `2dbc79531822fae27376883860e5edf8c98db36d`，491 个 Java 文件。
- 从公开 GitHub 仓库取得源码，只读存放于系统临时目录。此次对比的是以上提交，不是之前共存测试的 Fluid Logistics 1.3.3 二进制对应版本，也不覆盖所有历史版本。

## 方法

`tools/audit-java-similarity.py` 移除注释、包声明、import 后分词。第一遍保留标识符，第二遍把标识符、数字和字符串分别统一以筛查改名结构。用连续 25/40 token 窗口召回候选，每个 CCD 文件最多选三项，再用 SequenceMatcher 计算匹配片段。结果保存在 `outputs/java-similarity-results.json`。

这是启发式召回，不是全文件两两精确穷举，也不是 AST/控制流分析。归一化会把无关函数压成同一结构，不能把分数解释为复制率。未按字节比较资源或美术。

## 人工复核结论

没有在本轮候选中发现足以确认复制业务实现的连续片段。存在如下相似点，需要与来源结论分开：

- **SmartFaucetBlock / Fluid Logistics SmartFaucetBlock**：保留标识符最长命中 65 token，归一化 75 token。CCD 类仅 20 行，几乎全部是同名类声明、Codec、构造、codec() 和 getBlockEntityType()；外部类结构相同，注册入口不同。属于整个短包装类高度相似，必须如实记录；这种受框架约束的类自身信息量很低，不能单凭此确认复制。
- **CopperKitchenSinkBlock / Fluid Logistics CopperBasketBlock**：保留标识符最长 79 token。命中 rotate、mirror 以及 getRotatedBlockState 的签名部分，核心为 FACING 旋转镜像常规实现；不能按水槽/篮子业务算法重复解读。
- **SuperLavaFluid / Create: Fluid QuicksandFluid、PowderSnowFluid**：保留标识符最长 66 token。命中 Flowing 流体的 createFluidStateDefinition、getAmount、isSource(false)，属于标准 LEVEL 状态实现。
- **FluidArmAccessor / Create: Fluid ArmBlockEntityAccessor**：归一化最长 81 token。两边连续访问 inputs、outputs、interactionPointTag、updateInteractionPoints 等 Create 原生字段，并有顺序一致；CCD 还访问 heldItem、goggles 等状态，命名和接口集合不同。该处体现了相同原生字段适配方式，不能忽略，但未发现可归为自定义业务算法的复制内容。
- **FluidCargo 的归一化匹配**：Codec 与 StreamCodec 组合模式相似；属于序列化模板结构。
- **CCDClient 的归一化最高匹配 109 token**：连续注册调用，统一标识符后变成重复模式，不说明注册对象或功能实现相同。

## 核心物流补查

另外对 FluidStockItem、FluidPackageItem、FluidPackagerBlockEntity、CompositeRepackageHelper、SmartTankInventory、FluidArmBlockEntity 与两个对照目录逐文件进行 SequenceMatcher 最长片段筛查（使用 autojunk=True，因此这些值不是穷举精确最大值）。候选命中均短：Fluid Logistics 为 11～29 token，Create: Fluid 为 11～27 token。未把这些数值解释成全文件相似百分比。

人工检查 CCD FluidStockItem 与对照 FluidGhostStacks：CCD 用自己的 FluidCargo 数据组件存取身份，外部最新版通过 PackageResourceTypes/FluidProxyRegistry 委托；不是同一套方法体。CCD 的理包帮助器继承 Create PackageRepackageHelper，外部同类功能另有资源型接口和 Mixin 体系。功能相似不等于实现来源相同。

## 实际可确认的边界

- 可以说：本轮固定版本对比，没有发现明确的业务算法复制证据；主要命中为框架模板和短包装类。
- 不能说：全仓库零相似、所有历史版本均独立、绝无复制或改名复用。
- 上轮发现的 Fluid Logistics 反射兼容调用仍然存在；低相似性不改变“调用外部类”的事实。
- 本轮没有改写产品代码或为了降低相似分数重命名，也没有构建、启动客户端或重跑 GameTest。

如需进一步确认来源，应对上述短类/Accessor 的首次引入提交、开发记录和上游同期版本做时间线复核，并用带原生 Create/NeoForge 基线排除的 AST 工具继续检查。只有接口相似时不建议为降分改写标准实现。
