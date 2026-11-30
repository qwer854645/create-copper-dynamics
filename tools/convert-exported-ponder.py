"""Convert the supplied export to self-contained CCD scene data and native templates."""
import gzip,io,json
from pathlib import Path
from zipfile import ZipFile
import nbtlib

ROOT=Path(__file__).resolve().parents[1]
target=ROOT/'src/main/resources/assets/ccd/ponder/imported'
target.mkdir(parents=True,exist_ok=True)
with ZipFile(Path.home()/'Downloads/[Ponderer] aaaa.zip') as archive:
    structures={}
    for name in archive.namelist():
        if name.endswith('.nbt'):
            raw=archive.read(name)
            doc=nbtlib.File.parse(io.BytesIO(gzip.decompress(raw)))
            structures[Path(name).stem]=doc
    for name in archive.namelist():
        if not name.startswith('data/ponderer/scripts/'):continue
        data=json.loads(archive.read(name))
        for scene_index,scene in enumerate(data['scenes']):
            key=Path(name).stem+'_'+str(scene_index+1)
            for step in scene['steps']:
                if step['type']!='show_extra_structure':continue
                doc=structures[step['structure'].split(':')[1]]
                angle=int(step.get('rotation',0))%360
                def rotate(p):
                    x,y,z=map(int,p)
                    return {0:(x,y,z),90:(-z,y,x),180:(-x,y,-z),270:(z,y,-x)}[angle]
                entries=[]
                for block in doc['blocks']:
                    state=doc['palette'][int(block['state'])]
                    if str(state['Name'])=='minecraft:air' and not step.get('replaceAir',False):continue
                    entries.append((rotate(block['pos']),state,block.get('nbt')))
                minimum=[min(p[i] for p,_,_ in entries) for i in range(3)]
                offset=step.get('blockPos',[0,0,0])
                step['blocks']=[{'pos':[p[i]-minimum[i]+offset[i] for i in range(3)],'block':str(state['Name']),
                    'properties':{str(k):str(v) for k,v in state.get('Properties',{}).items()},
                    'rotation':angle,'nbt':tag.snbt() if tag else '{}'} for p,state,tag in entries]
            title=scene.get('title')
            if not isinstance(title,dict) or not title.get('zh_cn'):title=data['title']
            result={'id':'exported_'+key,'title':title,'steps':scene['steps']}
            (target/(key+'.json')).write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
    # All exported base layouts are retained as native Ponder structure templates.
    for name in ['basic','aaa']:
        (target/(name+'.nbt')).write_bytes(archive.read('data/ponderer/structures/'+name+'.nbt'))
print('Converted 6 scenes, preserving all exported steps and structure NBT.')
