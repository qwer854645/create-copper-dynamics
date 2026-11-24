"""Synchronize player-facing media names and effect descriptions."""
from pathlib import Path
import json
root=Path(__file__).resolve().parents[1]
for locale in ['zh_cn','en_us']:
 p=root/f'src/main/resources/assets/ccd/lang/{locale}.json';d=json.loads(p.read_text(encoding='utf-8'))
 for key,value in d.items():
  d[key]=value.replace('苔藓悬浊液','富生苔藓悬液').replace('Moss Suspension','Verdant Moss Suspension')
 d['item.ccd.conduit_energy_fluid_bucket.tooltip.behaviour2']=(
  '给予_潮涌能量 I_，持续 5 秒；雾化后为_潮涌能量 III_，持续 2.5 秒。' if locale=='zh_cn' else
  'Grants _Conduit Power I_ for 5 seconds; atomized fluid grants _Conduit Power III_ for 2.5 seconds.')
 p.write_text(json.dumps(d,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
