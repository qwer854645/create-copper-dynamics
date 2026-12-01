# 储罐燃烧室液体燃料

CCD 独立读取数据包中的 `data/<命名空间>/tank_liquid_fuels/*.json`，无需安装 CCA。
使用 `/reload` 重载。相同资源位置可覆盖内置文件；`"enabled": false` 禁用该文件。

```json
{
  "input": {"tag": "c:diesel", "amount": 100},
  "burn_time": 2400,
  "superheated": false,
  "priority": 0
}
```

- `input` 只能指定 `fluid`（流体 ID）或 `tag`（流体标签）其中之一。
- `amount` 是每次消耗的 mB，范围 1–4000；不足该量时保留液体，等待补充。
- `burn_time` 是该消耗量提供的游戏刻数，范围 1–10000，20 tick = 1 秒。
- `superheated` 默认为 false；true 提供超级加热。
- `priority` 默认为 0，数值高的规则优先；同优先级按资源位置排序。
- 匹配顺序：CCD 数据规则 → Liquid Fuel 接口 → CCA 液体燃烧配方 → 原生桶燃料。
- 普通燃料不会覆盖正在燃烧的超级燃料，创造燃烧室不消耗液体。

内置通用标签规则包括柴油、生物柴油、汽油、乙醇、植物油、原油、生物燃料和杂酚油。
原生熔岩和 CCD 高热熔岩不设默认数据规则，保留既有整桶燃烧行为。
此系统仅用于 CCD 储罐燃烧室，不为其他模组的机器注册燃料。
