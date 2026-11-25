import json
from pathlib import Path

root=Path(__file__).resolve().parents[1]
entries={
 'item.ccd.haunting_bucket.tooltip.behaviour2':(
    '接触时点燃生物并造成_火焰伤害_，同时施加_缓慢_与_虚弱_。',
    'Ignites entities and deals _fire damage_ on contact, while applying _Slowness_ and _Weakness_.'),
 'item.ccd.smoking_fluid_bucket.tooltip.condition2':(
    '接触流体或受到雾化气流影响时','When touching the fluid or exposed to its mist'),
 'item.ccd.smoking_fluid_bucket.tooltip.behaviour2':(
    '每秒造成_1 点烫伤伤害_，并施加_缓慢 I_ 3 秒；雾化后每秒造成_2 点伤害_，施加_缓慢 III_ 1.5 秒。',
    'Deals _1 point of scalding damage_ per second and applies _Slowness I_ for 3 seconds. Mist deals _2 points_ per second and applies _Slowness III_ for 1.5 seconds.'),
 'item.ccd.conduit_energy_fluid_bucket.tooltip.behaviour2':(
    '给予_潮涌能量_与_生命恢复_，持续 5 秒；雾化后持续 2.5 秒，效果等级不变。',
    'Grants _Conduit Power_ and _Regeneration_ for 5 seconds. Mist lasts 2.5 seconds without increasing effect levels.'),
}
for index,locale in enumerate(['zh_cn','en_us']):
 path=root/f'src/main/resources/assets/ccd/lang/{locale}.json'
 data=json.loads(path.read_text(encoding='utf-8'))
 data.update({key:value[index] for key,value in entries.items()})
 path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
