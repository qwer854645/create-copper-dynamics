"""Update display names only; registry and recipe identifiers remain stable."""
import json
from pathlib import Path

root=Path(__file__).resolve().parents[1]
names={
    'haunting':('缠魂熔火','Molten Soulfire'),
    'soul_stripping_reagent':('剥魂溶液','Soul-Stripping Solution'),
    'withering_fluid':('凋零原液','Withering Concentrate'),
    'tear_solution':('黑曜泪浆','Obsidian Tear Slurry'),
    'smoking_fluid':('熏制热油','Hot Smoking Oil'),
    'seething_reagent':('高热熔岩','Superheated Lava'),
    'purifying_solution':('辉光溶液','Radiant Solution'),
    'conduit_energy_fluid':('潮涌充能流体','Conduit-Charged Fluid'),
    'corrupting_fluid':('腐朽溶液','Decay Solution'),
}
for index,locale in enumerate(['zh_cn','en_us']):
    path=root/f'src/main/resources/assets/ccd/lang/{locale}.json'
    data=json.loads(path.read_text(encoding='utf-8'))
    replacements={data['fluid_type.ccd.'+identifier]:pair[index] for identifier,pair in names.items()}
    # Match longer names first, including occurrences in bucket names and help text.
    if index==0:replacements['泪液']='黑曜泪浆'
    for key,value in data.items():
        for old,new in sorted(replacements.items(),key=lambda pair:len(pair[0]),reverse=True):
            value=value.replace(old,new)
        data[key]=value
    for identifier,pair in names.items():
        name=pair[index]
        for prefix in ['fluid_type.ccd.','fluid.ccd.','block.ccd.']:
            data[prefix+identifier]=name
        data['fluid.ccd.flowing_'+identifier]=name
        data['item.ccd.'+identifier+'_bucket']=name+('桶' if index==0 else ' Bucket')
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
