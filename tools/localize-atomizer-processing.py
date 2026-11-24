import json
from pathlib import Path

root=Path(__file__).resolve().parents[1]
mods={
    'ccd':('流体的结合','Copper Dynamics'), 'create':('机械动力','Create'),
    'create_dragons_plus':('机械动力：龙之加','Create: Dragons Plus'),
    'create_more_catalysts':('机械动力：更多触媒','Create: More Catalysts'),
    'dndesires':('机械动力：梦想与欲望','Create: Dreams & Desires'),
    'garnished':('机械动力：缤纷彩石','Create: Garnished'),
    'create_aquatic_ambitions':('机械动力：瀚海雄心','Create: Aquatic Ambitions'),
    'createnuclear':('机械动力：核能','Create Nuclear'),
    'createnetherindustry':('机械动力：下界工业','Create Nether Industry'),
    'create_shimmer':('机械动力：微光','Create: Shimmer'),
}
types={
    'create':{'splashing':('批量洗涤','Bulk Washing'),'smoking':('批量烟熏','Bulk Smoking'),'blasting':('批量冶炼','Bulk Blasting'),'haunting':('批量缠魂','Bulk Haunting')},
    'ccd':{'bulk_gluing':('批量粘接','Bulk Gluing'),'sandblasting':('批量打磨','Bulk Polishing'),'atomizing':('自定义雾化','Custom Atomizing'),'potions':('药水喷雾','Potion Mist')},
}
for mod in ['create_dragons_plus','dndesires','garnished']:
    types[mod]={'freezing':('批量冷冻','Bulk Freezing'),'sanding':('批量砂磨','Bulk Sanding'),
        'ending':('批量末地加工','Bulk Ending'),'dragon_breathing':('批量龙息加工','Bulk Dragon Breathing'),
        'seething':('批量炽热加工','Bulk Seething')}
types['create_aquatic_ambitions']={'channeling':('批量潮涌','Bulk Channeling')}
types['create_more_catalysts']={key:(zh,en) for key,zh,en in [
    ('snow_flow','批量雪流','Bulk Snow Flow'),('sand_blow','批量砂吹','Bulk Sand Blowing'),
    ('breathed_wind','批量龙息风','Bulk Breathed Wind'),('tidal','批量潮涌','Bulk Tidal Processing')]}
for i,locale in enumerate(['zh_cn','en_us']):
    path=root/f'src/main/resources/assets/ccd/lang/{locale}.json'
    data=json.loads(path.read_text(encoding='utf-8'))
    data.update({
        'ccd.atomizer.processing':('当前加工方式：','Current Process:')[i],
        'ccd.atomizer.processing.none':('无可用加工方式','No Available Process')[i],
        'ccd.atomizer.processing.custom':('自定义加工','Custom Processing')[i],
        'ccd.atomizer.processing.name':('%s：%s','%s: %s')[i],
        'block.ccd.fluid_atomizer.tooltip.condition4':('过滤槽为空时接入红石脉冲','On a Redstone pulse with an empty filter slot')[i],
        'block.ccd.fluid_atomizer.tooltip.behaviour4':('循环切换当前流体可用的_加工方式_。每次脉冲切换一次，持续供电不会停止喷雾。','Cycles through the fluid’s available _processes_, once per pulse. A steady signal does not stop the mist.')[i],
    })
    for mod,names in mods.items():data['ccd.mod_name.'+mod]=names[i]
    for mod,entries in types.items():
        for kind,names in entries.items():data[f'ccd.processing.{mod}.{kind}']=names[i]
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
