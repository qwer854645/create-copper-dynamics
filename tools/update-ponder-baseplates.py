"""Match Create's alternating white concrete/snow baseplates without changing machinery."""
from pathlib import Path
import nbtlib
from nbtlib import Compound, String, Int

root = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/ccd/ponder'
for path in root.rglob('*.nbt'):
    data = nbtlib.load(path)
    palette = data['palette']
    indices = []
    for name in ('minecraft:white_concrete', 'minecraft:snow_block'):
        index = next((i for i, state in enumerate(palette) if str(state['Name']) == name and 'Properties' not in state), None)
        if index is None:
            index = len(palette)
            palette.append(Compound({'Name': String(name)}))
        indices.append(index)
    changed = False
    for block in data['blocks']:
        x, y, z = map(int, block['pos'])
        name = str(palette[int(block['state'])]['Name'])
        if y == 0 and 0 <= x < 5 and 0 <= z < 5 and name in (
            'minecraft:andesite', 'minecraft:white_concrete', 'minecraft:snow_block'
        ):
            index = indices[(x + z) % 2]
            if int(block['state']) != index:
                block['state'] = Int(index)
                changed = True
    if changed:
        data.save(path)
        print(path.relative_to(root))
