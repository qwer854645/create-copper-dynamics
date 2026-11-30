# 默认加工介质映射

默认兼容规则现在通过 `data/<namespace>/ccd/fluid_processing_defaults/<name>.json` 加载，不再由 FanCompat 的逐规则运行时循环负责匹配。

字段：`fluid` 为流体 ID 或 `#流体标签`，`processing_type` 为 Create 已注册的加工类型 ID，`priority` 为整数（越大越先匹配）。同路径可通过数据包覆盖；设置 `enabled: false` 可停用该文件。不存在的加工类型自动跳过。

这些是后备映射，与 `ccd/fluid_processing` 中用户显式映射分开，以保留旧版选择顺序。原有 29 条规则按原顺序使用递减优先级。覆盖微光、龙之加、Dungeons & Desires、Garnished、核能、下界工业与 More Catalysts。

标准 `#namespace:fan_processing_catalysts/<type>` 标签发现统一由 FluidProcessingMappings.discoveredCandidates 提供。FanCompat 不再自行扫描一次。FanCompat.RULES 继续保留给 JEI 与 Connected 触媒转换元数据，不再承担默认加工匹配。

细雪候选优先选择、染料颜色变体、通用龙息标签与蜂蜜/巧克力 ID 后备保持原行为，尚未迁移，避免改变旧版 select 与 candidates 的不同回退语义。产物过滤安全名单、染色预览和外部燃料 API 不属于本次重构范围。

回归新增逐流体核对：数据候选顺序与原 RULES 匹配结果完全相同。包含微光及其暮色森林依赖、其他加工提供者与 Improve 的环境中，262 项 GameTest 通过。
