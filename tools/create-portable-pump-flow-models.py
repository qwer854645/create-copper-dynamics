"""Create reverse body variants without changing the user's original body artwork."""
import json
from pathlib import Path

root=Path(__file__).resolve().parents[1]/'src/main/resources/assets/ccd'
states=root/'blockstates/portable_fluid_pump.json'
data=json.loads(states.read_text(encoding='utf-8'))
variants={}
for key,value in data['variants'].items():
    # Rerunning must use only the ordinary variants.
    if 'inverted=true' in key:
        continue
    key=key.replace(',inverted=false','')
    variants[key+',inverted=false']=value
    reverse=dict(value)
    name=value['model'].split('/')[-1]
    reverse['model']='ccd:block/'+name+'_reversed'
    variants[key+',inverted=true']=reverse
for roll in range(4):
    name='portable_fluid_pump'+(f'_roll_{roll}' if roll else '')+'_reversed'
    # Apply reversal in the body's local frame before the existing roll transform.
    model={'parent':'ccd:block/portable_fluid_pump/body','transform':{'rotation':{'y':180},'origin':'center'}} if roll==0 else {
        'parent':'ccd:block/portable_fluid_pump_reversed','transform':{'rotation':{'z':-90*roll},'origin':'center'}}
    (root/'models/block'/f'{name}.json').write_text(json.dumps(model,indent=2)+'\n',encoding='utf-8')
states.write_text(json.dumps({'variants':variants},indent=2)+'\n',encoding='utf-8')
print('Generated reverse body models and',len(variants),'orientation/flow variants')
