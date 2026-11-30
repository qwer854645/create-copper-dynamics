"""Import only the new CCD storyboards from the second user export."""
import gzip
import io
import json
from pathlib import Path
from zipfile import ZipFile
import nbtlib

root = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/ccd'
selected = {'copper_collection_grate', 'fluid_access_port', 'fluid_bridge', 'fluid_transmitter', 'tank_blaze_burner', 'three_way_valve', 'fluid_atomizer'}
english = {
    'copper_collection_grate': ['Collecting Fluids', 'Copper Collection Grates collect fluid touching their top face', 'The filter slot restricts collection to the selected fluid', 'A Redstone Signal stops the Smart Collection Grate'],
    'fluid_access_port': ['Extending Fluid Access', 'Fluid Access Ports provide additional interaction faces for a container', 'Multiple Access Ports can connect to the same container', 'Access Ports cannot be connected in series', 'A Redstone Signal disables the port'],
    'fluid_bridge': ['Connecting Two Containers', 'A Fluid Bridge provides an interface to two containers at once', 'Multiple bridges can connect to the same pair of containers', 'Fluid Bridges cannot be connected in series', 'A Redstone Signal disables the bridge'],
    'fluid_transmitter': ['Transferring Fluids', 'Fluid Transmitters transfer fluid directly', 'The filter slot restricts transfer to the selected fluid', 'A Redstone Signal pauses the transmitter'],
    'tank_blaze_burner': ['Liquid Fuel for Blaze Burners', 'Blaze Burners normally cannot use fluid fuels directly', 'Tank Blaze Burners can use liquid fuel from their tank', 'Super Lava brings the burner to a superheated state'],
    'three_way_valve': ['Three-Way Fluid Valve'],
    'fluid_atomizer': ['Filtering and Selecting Processing', 'Use a filter to restrict processing to specific recipes', 'When multiple addons use the same fluid as a processing medium', 'A Redstone Pulse can switch between processing types'],
}
langs = {locale: json.loads((root / f'lang/{locale}.json').read_text(encoding='utf-8')) for locale in ('zh_cn', 'en_us')}
with ZipFile(Path.home() / 'Downloads/[Ponderer] aaaaa.zip') as archive:
    structures = {Path(n).stem: nbtlib.File.parse(io.BytesIO(gzip.decompress(archive.read(n)))) for n in archive.namelist() if n.endswith('.nbt')}
    for name in sorted(selected):
        data = json.loads(archive.read(f'data/ponderer/scripts/{name}.json'))
        for index, scene in enumerate(data['scenes'], 1):
            if name == 'fluid_atomizer' and index != 3:
                continue
            key = f'{name}_{index}'
            title = scene.get('title')
            if not isinstance(title, dict) or not title.get('zh_cn'):
                title = data['title']
            title = {'zh_cn': title['zh_cn'], 'en_us': english[name][0]}
            text_index = 0
            for step in scene['steps']:
                if step['type'] == 'text':
                    text_index += 1
                    text = step['text']
                    step['text'] = {'zh_cn': text['zh_cn'] if isinstance(text, dict) else text, 'en_us': english[name][text_index]}
                if step['type'] != 'show_extra_structure':
                    continue
                doc = structures[step['structure'].split(':')[1]]
                angle = int(step.get('rotation', 0)) % 360
                entries = []
                for block in doc['blocks']:
                    state = doc['palette'][int(block['state'])]
                    if str(state['Name']) == 'minecraft:air' and not step.get('replaceAir', False):
                        continue
                    x, y, z = map(int, block['pos'])
                    pos = {0: (x,y,z), 90: (-z,y,x), 180: (-x,y,-z), 270: (z,y,-x)}[angle]
                    entries.append((pos, state, block.get('nbt')))
                minimum = [min(p[i] for p, _, _ in entries) for i in range(3)]
                offset = step.get('blockPos', [0,0,0])
                step['blocks'] = [{'pos': [p[i]-minimum[i]+offset[i] for i in range(3)], 'block': str(state['Name']), 'properties': {str(k):str(v) for k,v in state.get('Properties', {}).items()}, 'rotation': angle, 'nbt': tag.snbt() if tag else '{}'} for p,state,tag in entries]
            result = {'id': 'exported_'+key, 'title': title, 'steps': scene['steps']}
            (root / f'ponder/imported/{key}.json').write_text(json.dumps(result, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
            for locale, lang in langs.items():
                prefix = 'ccd.ponder.'+result['id']
                lang[prefix+'.header'] = title[locale]
                for i, step in enumerate((s for s in scene['steps'] if s['type']=='text'), 1):
                    lang[prefix+f'.text_{i}'] = step['text'][locale]
for locale, lang in langs.items():
    (root / f'lang/{locale}.json').write_text(json.dumps(lang, ensure_ascii=False, indent=2)+'\n', encoding='utf-8')
print('Imported seven CCD scenes; existing imported scenes unchanged.')
