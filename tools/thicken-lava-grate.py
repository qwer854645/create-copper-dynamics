"""Extrude the existing Create grate's opaque pixels without changing its artwork or UVs."""
import json
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
path = ROOT / 'src/main/resources/assets/ccd/models/block/copper_lava_basin.json'
model = json.loads(path.read_text(encoding='utf-8'))
image = Image.open(ROOT / 'outputs/lava-cage-user-art/reference/assets/create/textures/block/item_drain_top.png').convert('RGBA')
assert image.size == (16, 16)
opaque = lambda x, z: 2 <= x < 14 and 2 <= z < 14 and image.getpixel((x, z))[3] >= 128
elements = [e for e in model['elements'] if e.get('name') != 'top' and not e.get('name', '').startswith('grate_pixel_')]
for z in range(2, 14):
    for x in range(2, 14):
        if not opaque(x, z):
            continue
        # Use one opaque texel for each wall so the cutout cannot erase the new thickness.
        faces = {
            'up': {'uv': [x, z, x + 1, z + 1], 'texture': '#5'},
            'down': {'uv': [x, z, x + 1, z + 1], 'texture': '#5'},
        }
        for side, dx, dz in [('north', 0, -1), ('south', 0, 1), ('west', -1, 0), ('east', 1, 0)]:
            if not opaque(x + dx, z + dz):
                faces[side] = {'uv': [x, z, x + 1, z + 1], 'texture': '#5'}
        elements.append({'name': f'grate_pixel_{x}_{z}', 'from': [x, 14, z], 'to': [x + 1, 15, z + 1], 'faces': faces})
model['elements'] = elements
path.write_text(json.dumps(model, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
print(f'Extruded {sum(e.get("name", "").startswith("grate_pixel_") for e in elements)} opaque grate pixels, Y=14..15')
