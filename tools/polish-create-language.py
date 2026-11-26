"""Normalize player-facing wording against Create 6.0.10 translations."""
import json
from pathlib import Path

root=Path(__file__).resolve().parents[1]
replacements={
 '动力移液臂':'流体机械臂','移液臂':'流体机械臂',
 '库存链接器':'仓储连接站','存量转信器':'仓储连接站',
 '右键点击':'右击','左键点击':'左击',
 '应力口':'传动轴口','注液模式':'灌注模式',
}
for locale in ['zh_cn','en_us']:
 path=root/f'src/main/resources/assets/ccd/lang/{locale}.json'
 data=json.loads(path.read_text(encoding='utf-8'))
 if locale=='zh_cn':
  for key,value in data.items():
   for old,new in replacements.items():value=value.replace(old,new)
   data[key]=value
  data.update({
   'ccd.processing.ccd.sandblasting':'批量喷砂',
   'block.ccd.fluid_gauge.tooltip.control3':'长按右键打开设置时',
   'block.ccd.fluid_gauge.tooltip.action3':'设置_目标存量_。数量以 mB 为单位；设为 0 时只监控库存。',
   'block.ccd.fluid_hatch.tooltip.summary':'通过舱口使用_手持容器_或_流体机械臂_存取背后容器中的流体。',
   'block.ccd.buffer_pump.tooltip.summary':'使用_旋转力_输出储存的流体。',
   'block.ccd.buffer_pump.tooltip.action1':'向内部的_2000 mB 储罐_注液，也可通过管道输入。',
   'block.ccd.fluid_arm.tooltip.behaviour3':'将置物台或传送带设为_输出点_，按配方灌注物品。灌注模式过滤_产物_，搬运模式过滤_流体_。',
   'block.ccd.fluid_atomizer.tooltip.behaviour4':'循环切换当前流体可用的_加工方式_。每次脉冲切换一次，持续供电时仍会喷雾。',
   'item.ccd.conduit_energy_fluid_bucket.tooltip.condition1':'安装更多触媒或瀚海雄心，气流经过流体或装入雾化器时',
   'item.ccd.conduit_energy_fluid_bucket.tooltip.behaviour1':'使用对应配方_批量加工物品_。雾化器中过滤槽为空时，可用红石脉冲切换加工方式。',
  })
 else:
  data['ccd.processing.ccd.sandblasting']='Bulk Sandblasting'
  data['item.ccd.conduit_energy_fluid_bucket.tooltip.condition1']='With Create: More Catalysts or Create: Aquatic Ambitions'
  data['item.ccd.conduit_energy_fluid_bucket.tooltip.behaviour1']='_Processes items in bulk_ using the matching recipes. With an empty filter slot, Redstone pulses cycle the Atomizer’s available processes.'
 path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')

# Keep generated Ponder captions consistent with the language files.
path=root/'tools/rewrite-ponder-localization.py'
text=path.read_text(encoding='utf-8')
for old,new in replacements.items():text=text.replace(old,new)
path.write_text(text,encoding='utf-8')
