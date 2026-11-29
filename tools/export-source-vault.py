"""Export the existing 3x3x3 vault concept as a self-contained Blockbench project."""
import base64
import io
import json
import sys
import uuid
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]


def export(target):
    textures, elements, groups = [], [], {}

    def texture(name, path, tint=None):
        image = Image.open(path).convert('RGBA')
        size = image.width
        image = image.crop((0, 0, size, size))
        if tint:
            image.putdata([tuple(round(pixel[c] * tint[c]) for c in range(3)) + (pixel[3],)
                           for pixel in image.getdata()])
        data = io.BytesIO()
        image.save(data, format='PNG')
        index = len(textures)
        textures.append(dict(name=name, id=str(index), uuid=str(uuid.uuid4()), mode='bitmap',
                             width=size, height=size, uv_width=16, uv_height=16,
                             render_mode='default', visible=True,
                             source='data:image/png;base64,' + base64.b64encode(data.getvalue()).decode()))
        return index

    base = ROOT / 'src/main/resources/assets/ccd/textures/block'
    copper = texture('CCD_copper_basin_side.png', base / 'copper_water_basin/side.png')
    metal = texture('CCD_tank_inner.png', base / 'smart_fluid_tank/fluid_tank_inner.png')
    glass = texture('CCD_tank_window.png', base / 'smart_fluid_tank/fluid_tank_window.png')
    water = texture('Minecraft_water_preview_first_frame.png',
                    ROOT / 'outputs/source-vault-concept/reference/assets/minecraft/textures/block/water_still.png',
                    (.25, .47, .89))

    def box(group, name, a, b, tex):
        key = str(uuid.uuid4())
        elements.append(dict(name=name, type='cube', uuid=key, box_uv=False, from_=a, to=b,
                             origin=[24, 24, 24], rotation=[0, 0, 0], rescale=False,
                             faces={side: dict(uv=[0, 0, 16, 16], texture=tex, rotation=0)
                                    for side in ['north', 'east', 'south', 'west', 'up', 'down']}))
        elements[-1]['from'] = elements[-1].pop('from_')
        groups.setdefault(group, []).append(key)

    for x in [2, 40]:
        for z in [2, 40]:
            box('铜框与顶盖', f'角柱_{x}_{z}', [x, 2, z], [x+6, 45, z+6], copper)
    for name, a, b, tex in [
        ('铜底座', [2, 2, 2], [46, 8, 46], copper),
        ('底部支承', [4, 0, 4], [44, 2, 44], metal),
        ('上沿铜框', [2, 41, 2], [46, 46, 46], copper),
        ('顶盖', [5, 46, 5], [43, 48, 43], metal),
        ('检修盖', [16, 47, 16], [32, 48, 32], copper)]:
        box('铜框与顶盖', name, a, b, tex)
    for z in [5, 43]:
        box('观察窗', f'前后窗_{z}', [8, 8, z], [40, 41, z+.05], glass)
    for x in [5, 43]:
        box('观察窗', f'侧窗_{x}', [x, 8, 8], [x+.05, 41, 40], glass)
    for z in [0, 45]:
        box('管道接口', f'前后接口外圈_{z}', [19, 3, z], [29, 13, z+3], metal)
        box('管道接口', f'前后接口内圈_{z}', [21, 5, z-.05], [27, 11, z+3.05], copper)
    for x in [0, 45]:
        box('管道接口', f'侧接口外圈_{x}', [x, 3, 19], [x+3, 13, 29], metal)
        box('管道接口', f'侧接口内圈_{x}', [x-.05, 5, 21], [x+3.05, 11, 27], copper)
    box('液位计', '液位计底板', [35, 10, 46.1], [39, 38, 47], metal)
    for y in range(12, 37, 4):
        box('液位计', f'刻度_{y}', [34, y, 47.2], [35.5, y+.5, 47.3], copper)
    box('流体显示_满液面_可隐藏', '内部水体_游戏中由渲染器绘制', [8.3, 8.1, 8.3], [39.7, 40, 39.7], water)
    box('流体显示_满液面_可隐藏', '液位计水体', [36, 11, 47.1], [38, 37, 47.2], water)
    model = dict(meta=dict(format_version='4.10', model_format='free', box_uv=False),
                 name='流体源库_3x3x3_造型草案', model_identifier='ccd:fluid_source_vault_concept',
                 credit='CCD concept geometry; existing CCD textures and Minecraft water preview, not new original artwork.',
                 resolution=dict(width=16, height=16), elements=elements, textures=textures,
                 outliner=[dict(name=name, uuid=str(uuid.uuid4()), origin=[24,24,24],
                                rotation=[0,0,0], children=children, visibility=True, export=True)
                           for name, children in groups.items()])
    target = Path(target)
    if target.exists():
        raise FileExistsError(f'Refusing to overwrite: {target}')
    target.write_text(json.dumps(model, ensure_ascii=False, indent=2), encoding='utf-8')
    loaded = json.loads(target.read_text(encoding='utf-8'))
    assert len(loaded['elements']) == 31
    assert all(t['source'].startswith('data:image/png;base64,') for t in loaded['textures'])
    print(f'{target}: {len(elements)} cubes, {len(textures)} embedded textures')


if __name__ == '__main__':
    export(sys.argv[1])
