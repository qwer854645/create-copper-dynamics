# Create: Fluid / Fluid Logistics 代码依赖检查

检查日期：2026-11-30。对象：本地工作树；包括现有未提交修改。将用户所称 fluid 理解为 Create: Fluid，fluidLogistic 理解为 Fluid Logistics。

更新：后续深入检查已移除本文记录的 `com.yision.fluidlogistics` 反射调用、专用混合订单测试、细雪 ID 候选及测试脚本安装选项。本文以下内容保留为清理前的发现记录；当前状态见 `fluid-code-provenance-followup.md`。仍保留其他模组自身桥接和用于拒绝不明混合货载的加载检测，不能宣称零名称关联。

## 结论

不能断言“没有使用这两个模组的任何代码”：存在 Fluid Logistics 可选运行时 API 调用。未发现 Create: Fluid 的导入、类调用或构建依赖。未发现二者的实现代码直接打包在 src 中，但没有做两个上游仓库的完整源码相似性比对，因此不能据此保证绝无复制、改名或历史衍生实现。

## 已确认的引用

- `src/main/java/dev/ccd/compat/ImproveFluidCompat.java:29`：仅在加载 fluidlogistics、CCD 自有包裹读取为空且不是 CCD 密封包裹时，反射调用 `com.yision.fluidlogistics.api.packager.PackageResources.inspectPackage`。
- 同文件第 34 行：反射调用 `com.yision.fluidlogistics.compat.ghost.FluidGhostStacks.getFluid`。这是外部兼容类调用，不能仅称为无实现依赖的公开 API。
- `src/main/java/dev/ccd/CCDFluids.java:69`：查询 `fluidlogistics:powder_snow` 注册项，作为细雪流体候选。属于注册表互操作。
- `src/main/java/dev/ccd/gametest/ImproveCompatTests.java:20`：测试反射调用外部 FluidGhostStacks。测试位于 main 源集，属于构建产物来源的一部分。
- `src/main/java/dev/ccd/gametest/PowderSnowCompatTests.java:22`：细雪共存测试识别上述注册 ID。
- `tools/test-improve-compat.ps1`：可选复制 Fluid Logistics 1.3.3 JAR 进入测试环境，结束后恢复；不是 Gradle 构建依赖或嵌入式依赖。

## 名称相同但属于其他模组的桥接

Improve、Couriers、Phantom 的多个 Mixin 指向这些模组自己的 `compat.fluidlogistics` 包。包路径出现 fluidlogistics 不等于目标类由 Fluid Logistics 提供。例如 ImproveBatchRepackMixin 指向 `com.molox.createimp.compat.fluidlogistics.FluidResourceRepackCompat`；CourierStockMixin 指向 `com.kreidev.cmpackagecouriers.compat.fluidlogistics.CFLBridge`。

## 已检查范围与证据

- 扫描 src 中 Java 导入、字符串类名、反射、资源命名空间、Mixin 目标；检查 build.gradle 与 neoforge.mods.toml。
- 未发现这两个模组的编译、运行或必需依赖声明；src 下没有 JAR、CLASS、ZIP 二进制文件。开发 run/mods 中未发现这两个模组的对应文件名。
- 抽查 FluidStockItem、CompositeRepackageHelper、ImproveFluidCompat 和 ImproveBatchRepackMixin。物流身份由 CCD FluidCargo 组件存储，理包继承 Create PackageRepackageHelper。
- 历史提交 d924201 明确新增 Fluid Logistics 共存 API 调用；旧文档关于未读取/复用实现的表述仅说明当时工作范围，不是全仓库来源保证。
- 未读取或反编译这两个上游的实现进行比较。本报告区分“调用上游类”和“复制上游实现”。

## 隔离验证

执行 `powershell -ExecutionPolicy Bypass -File tools/test-improve-compat.ps1 -WithoutImprove`，环境排除可选开发模组。编译与测试服务器启动成功，完成 247 项 GameTest，4 项 required 失败，不能宣称全量通过：

- handdrivesavereloadrestoresremainingtimeanddirection
- creativevaultexchangekeepsheldcontainer
- movedpumpusesdestinationredstoneinsteadofsavedsignal
- wrenchtransfersrealfilterwithoutrefundinganextraitem

日志：`outputs/improve-absent-tests.log`。本轮未改动产品实现，也未确认失败根因。无模组启动证明当前测试路径不需要这两个模组，不能证明源代码没有复制来源或所有运行路径均不依赖上游。

## 若要求彻底无调用

需要移除 ImproveFluidCompat 中读取外部包裹的反射分支及对应混合订单测试，并移除外部细雪 ID 的识别与对应测试。这会取消这些共存能力。若要求连名字和适配入口也不存在，还需另行处理 Improve/Couriers/Phantom 的相关桥接；这些桥接属于其他模组的接口，不能一并按 Fluid Logistics 实现删除。本次检查没有删除这些既有兼容功能。
