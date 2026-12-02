"""Concise status headings; native container/kinetic wording remains upstream."""
import json
from pathlib import Path
root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/ccd/lang'
changes={
 'ccd.goggles.pumping':('泵送参数：','Pumping Stats:'),
 'ccd.gui.goggles.transfer':('输送：','Transfer:'),
 'ccd.gui.goggles.valve':('阀门：','Valve:'),
 'ccd.gui.goggles.faucet':('龙头：','Faucet:'),
 'ccd.gui.goggles.water_supply':('供水：','Water Supply:'),
 'ccd.gui.goggles.packager':('打包：','Packaging:'),
 'ccd.gui.goggles.fluid_arm':('移液：','Fluid Transfer:'),
 'ccd.gui.goggles.collection':('集液：','Collection:'),
 'ccd.gui.goggles.atomizer':('雾化：','Atomizing:'),
 'ccd.tank_burner.heating':('加热：','Heating:'),
 'ccd.tank_burner.remaining_label':('剩余时间：','Time Remaining:'),
 'ccd.smart_collection_grate.active':('收集中','Collecting'),
 'ccd.fluid_arm.status.waiting_output':('等待输出','Waiting for Output'),
 'ccd.goggles.range':('单侧距离：','Range per Side:'),
}
for column,locale in enumerate(('zh_cn','en_us')):
 p=root/(locale+'.json');text=p.read_text(encoding='utf-8');data=json.loads(text)
 for k,values in changes.items():
  text=text.replace(json.dumps(k)+': '+json.dumps(data[k],ensure_ascii=False),json.dumps(k)+': '+json.dumps(values[column],ensure_ascii=False))
 p.write_text(text,encoding='utf-8',newline='\n')
