"""One-time import of existing fluid tints into independent editable animation sheets.

Existing outputs are never overwritten: subsequent art edits belong to each fluid.
Source sheets are the project's existing processing_medium textures; no new artwork.
"""
import json
import re
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
TEXTURES = ROOT / 'src/main/resources/assets/ccd/textures/block'
colors = {'haunting': 0xff59c8c5, 'slime': 0xff82c66a}
source = (ROOT / 'src/main/java/dev/ccd/compat/ProcessingMedia.java').read_text(encoding='utf-8')
colors.update({name: int(color, 16) for name, color in re.findall(r'new Medium\("([^"]+)",(0x[0-9a-fA-F]+),', source)})
preview = Image.new('RGB', (640, ((len(colors)+3)//4)*130), '#242629')
draw = ImageDraw.Draw(preview)
for index, (name, color) in enumerate(colors.items()):
    folder = TEXTURES / 'fluid' / name
    folder.mkdir(parents=True, exist_ok=True)
    for kind in ['still', 'flow']:
        target = folder / (kind + '.png')
        original = TEXTURES / ('processing_medium_' + kind + '.png')
        if not target.exists():
            image = Image.open(original).convert('RGBA')
            channels = [(color >> shift) & 255 for shift in [16, 8, 0, 24]]
            image.putdata([tuple(value * tint // 255 for value, tint in zip(pixel, channels)) for pixel in image.getdata()])
            image.save(target)
            target.with_suffix('.png.mcmeta').write_bytes(original.with_suffix('.png.mcmeta').read_bytes())
        image = Image.open(target).convert('RGBA')
        assert image.size == Image.open(original).size
        assert target.with_suffix('.png.mcmeta').read_bytes() == original.with_suffix('.png.mcmeta').read_bytes()
        frame_size = image.width if kind == 'still' else image.width // 2
        frame = image.crop((0, 0, frame_size, frame_size)).resize((56, 56), Image.Resampling.NEAREST)
        x, y = (index % 4)*160, (index // 4)*130
        preview.paste(frame, (x + (8 if kind == 'still' else 80), y+32), frame)
    draw.text((x+8, y+8), name, fill='white')
    draw.text((x+8, y+96), 'still     flow', fill='#c0c0c0')
out = ROOT / 'outputs/fluid-colored-textures'
out.mkdir(parents=True, exist_ok=True)
preview.save(out / 'preview.png')
manifest = {'source': 'Existing CCD processing_medium animation sheets',
            'operation': 'Original RGBA multiplied by the previous runtime ARGB tint; dimensions and animation metadata preserved.',
            'editing': 'Edit each fluid/<name>/still.png and flow.png directly. This importer skips existing files.',
            'colors': {name: f'{color:08x}' for name, color in colors.items()}}
(TEXTURES / 'fluid' / 'SOURCE.json').write_text(json.dumps(manifest, indent=2)+'\n', encoding='utf-8')
print(f'{len(colors)} fluids: independent still/flow sheets and animation metadata; preview: {out / "preview.png"}')
