# 发布包与开发测试隔离

正常 `build` / `jar` 排除 `dev/ccd/gametest`、两个客户端验证器、DeviceMeasurements 与三个采样/节拍 Mixin，以及 ccd、ccd_opt、ccd_perf 的测试空模板。发布 JAR 内的 ccd.mixins.json 同步移除这三个测试 Mixin；源码和开发资源中的配置保持完整，runClient、runGameTestServer 和 performanceServer 仍可使用开发工具。

清理已无注册的八个旧思索方法、其专用 corner/washedIron 帮助器、无调用的 ThirdPartyOutputFilters.find，以及 atomizing.nbt、stock_amount_mb.png 和生成脚本。其余共用思索模板、用户素材备份、性能记录和未提交的其他工作不删除。旧字幕暂保留，避免混入工作区其他来源的文案编辑。

验证：正式 JAR 不含上述测试类/模板，所有注册 Mixin 都有对应 class；开发版 Mixin 配置仍包含性能工具。开发环境 268 项 GameTest 全部通过。此次以现有 alpha.37 版本号构建验证，build/libs 中同名 JAR 已更新，不等同于发布新版本。

Git 删除表示从当前版本移除文件；历史提交仍保留，不重写仓库历史。
