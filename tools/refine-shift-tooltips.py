"""Keep Shift summaries brief and operation details in native condition/control pairs."""
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/ccd/lang'
changes = {
 'block.ccd.fluid_atomizer.tooltip.summary': ('消耗流体，为气流提供_批量加工_或_生物效果_。', 'Consumes fluid to add _processing_ or _entity effects_ to an air current.'),
 'block.ccd.fluid_atomizer.tooltip.condition3': ('加工物品时', 'When processing items'),
 'block.ccd.fluid_atomizer.tooltip.behaviour3': ('加工速度为鼓风机的_两倍_。', 'Processes items at _twice_ the speed of an Encased Fan.'),
 'block.ccd.portable_fluid_pump.tooltip.summary': ('由_手动操作_或_旋转力_驱动的短距离流体泵。', 'A short-range fluid pump driven _by hand_ or with _Rotational Force_.'),
 'block.ccd.portable_fluid_pump.tooltip.behaviour1': ('短暂输出_旋转力_；自身流量为同转速下的 _4 倍_。', 'Briefly supplies _Rotational Force_. Its own flow rate is _quadrupled_ at the same speed.'),
 'block.ccd.tank_blaze_burner.tooltip.behaviour2': ('右击打开相邻库存终端的_订货界面_。使用管道或动力移液臂向储罐供液。', 'Right-click to _order_ from the adjacent Stock Ticker. Supply fluid through pipes or a Mechanical Pipetting Arm.'),
 'block.ccd.tank_blaze_burner.tooltip.behaviour3': ('在有效驾驶位置接收并执行_列车时刻表_，无需消耗燃料。', 'Accepts _Train Schedules_ in a valid controlling position. Driving requires no fuel.'),
 'block.ccd.fluid_source_vault.tooltip.behaviour1': ('需要 _3×3×3_ 的放置空间。', 'Requires a _3×3×3_ space.'),
 'block.ccd.fluid_source_vault.tooltip.behaviour2': ('通过四侧底部的_接口_存取流体。可无限供应的流体及所需注入量遵循_软管滑轮配置_。', 'Use the four bottom side _ports_. Eligible fluids and the required volume follow the _Hose Pulley settings_.'),
 'block.ccd.buffer_pump.tooltip.behaviour1': ('将暂存流体从出口_泵出_，不会主动从相邻容器抽液。', '_Pumps out_ stored fluid through the outlet. Does not draw from adjacent containers.'),
 'block.ccd.fluid_repackager.tooltip.condition1': ('处理无订单包裹时', 'When combining unassigned packages'),
 'block.ccd.fluid_repackager.tooltip.behaviour1': ('合并同址的_铜包裹与纸壳包裹_，不包含散装物品。', 'Combines _Copper and Cardboard Packages_ sharing an address. Does not include loose items.'),
 'item.ccd.soul_stripping_reagent_bucket.tooltip.behaviour2': ('清除_负面效果_；持续接触每 20 秒恢复 _1 点生命_，并快速伤害_亡灵_。', 'Removes _harmful effects_. Continuous contact restores _1 health every 20 seconds_ and rapidly damages _undead_.'),
}
for column, locale in enumerate(('zh_cn', 'en_us')):
    path = root / f'{locale}.json'
    with path.open(encoding='utf-8', newline='') as stream:
        text = stream.read()
    data = json.loads(text)
    for key, pair in changes.items():
        entry = json.dumps(key) + ': ' + json.dumps(pair[column], ensure_ascii=False)
        if key in data:
            text = text.replace(json.dumps(key) + ': ' + json.dumps(data[key], ensure_ascii=False), entry)
        else:
            ending = text.rfind('}')
            prefix = text[:ending].rstrip()
            text = prefix + ',\n  ' + entry + '\n' + text[ending:]
    with path.open('w', encoding='utf-8', newline='') as stream:
        stream.write(text)
