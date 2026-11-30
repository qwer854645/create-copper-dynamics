"""Import the user's whole-vault model, centered on its middle shell."""
import json
import shutil
from pathlib import Path

root=Path(__file__).resolve().parents[1]
assets=root/'src/main/resources/assets/ccd'
source=Path.home()/'Downloads'
model=assets/'models/block/fluid_source_vault.json'
assert not model.exists(), 'Inspect existing artwork before replacing it'
shutil.copyfile(source/'a.json',model)
textures=assets/'textures/block/fluid_source_vault'
textures.mkdir(parents=True,exist_ok=True)
for name in ['fluid_source_vault_side.png','fluid_source_vault_top.png']:
    assert not (textures/name).exists()
    shutil.copyfile(source/name,textures/name)
def save(path,data):
    path.write_text(json.dumps(data,indent=2)+'\n',encoding='utf-8')
save(assets/'models/block/fluid_source_vault_empty.json',{'parent':'minecraft:block/block','textures':{'particle':'ccd:block/fluid_source_vault/fluid_source_vault_side'},'elements':[]})
rotations={'up':{},'down':{'x':180},'north':{'x':90},'south':{'x':270},'east':{'x':90,'y':90},'west':{'x':90,'y':270}}
variants={}
for x in range(3):
    for y in range(3):
        for z in range(3):
            for facing,rotation in rotations.items():
                center=x==y==z==1
                variants[f'x={x},y={y},z={z},facing={facing}']={'model':'ccd:block/fluid_source_vault' if center else 'ccd:block/fluid_source_vault_empty',**(rotation if center else {})}
save(assets/'blockstates/fluid_source_vault.json',{'variants':variants})
save(assets/'models/item/fluid_source_vault.json',{'parent':'ccd:block/fluid_source_vault','display':{
    'gui':{'rotation':[30,225,0],'translation':[0,0,0],'scale':[.208]*3},
    'ground':{'rotation':[0,0,0],'translation':[0,3,0],'scale':[.083]*3},
    'fixed':{'rotation':[0,0,0],'translation':[0,0,0],'scale':[.167]*3},
    'thirdperson_righthand':{'rotation':[75,45,0],'translation':[0,2.5,0],'scale':[.125]*3},
    'firstperson_righthand':{'rotation':[0,45,0],'translation':[0,0,0],'scale':[.133]*3}}})
assert model.read_bytes()==(source/'a.json').read_bytes()
print('Original artwork imported byte-for-byte; 162 states, one visible center per structure.')
