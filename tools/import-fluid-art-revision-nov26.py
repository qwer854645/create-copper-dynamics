"""Import five supplied revisions verbatim, then inspect every CCD fluid animation."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
from datetime import datetime
import json
from PIL import Image

root = Path(__file__).resolve().parents[1]
source = Path('C:/Users/Administrator/Downloads') / '\u65b0\u5efa\u6587\u4ef6\u5939'
textures = root / 'src/main/resources/assets/ccd/textures/block'
out = root / 'outputs/fluid-art-revision-nov26'
out.mkdir(parents=True, exist_ok=True)
changes = [('corrupting_fluid', 'still'), ('corrupting_fluid', 'flow'),
           ('tear_solution', 'still'), ('tear_solution', 'flow'), ('purifying_solution', 'flow')]
backup = out / ('before-' + datetime.now().strftime('%Y%m%d-%H%M%S') + '.zip')
with ZipFile(backup, 'w', ZIP_DEFLATED) as archive:
    for name, kind in changes:
        target = textures / 'fluid' / name / (kind + '.png')
        supplied = source / name / (kind + ' (2).png')
        assert supplied.read_bytes() == (source / name / (kind + ' (3).png')).read_bytes()
        assert Image.open(supplied).size == Image.open(target).size
        archive.write(target, str(target.relative_to(root)))
for name, kind in changes:
    (textures / 'fluid' / name / (kind + '.png')).write_bytes((source / name / (kind + ' (2).png')).read_bytes())

files = sorted((textures / 'fluid').glob('*/*.png'))
files += [textures / (name + '.png') for name in ['quicksand_still', 'quicksand_flow', 'processing_medium_still', 'processing_medium_flow']]
report = []
warnings = []
previews = []
for path in files:
    image = Image.open(path).convert('RGBA')
    meta = json.loads(path.with_suffix('.png.mcmeta').read_text())['animation']
    width = meta.get('width', min(image.size))
    height = meta.get('height', min(image.size))
    assert image.width % width == 0 and image.height % height == 0, path
    count = (image.width // width) * (image.height // height)
    assert meta.get('frametime', 1) > 0, path
    for frame in meta.get('frames', range(count)):
        index = frame if isinstance(frame, int) else frame['index']
        assert 0 <= index < count, path
    frames = [image.crop((0, y, width, y+height)) for y in range(0, image.height, height)]
    alpha = image.getchannel('A').getextrema()
    assert alpha[1] > 0, path
    label = str(path.relative_to(textures))
    distinct = len({frame.tobytes() for frame in frames})
    if distinct == 1 and count > 1:
        warnings.append(label + ': all animation frames identical')
    report.append({'file': label, 'size': image.size, 'frame_size': [width,height], 'frames': count,
                   'distinct_frames': distinct, 'alpha_range': alpha})
    previews.append((label, frames))

# Show every frame at integer scale; this is a contact sheet, not a texture rewrite.
sheet = Image.new('RGBA', (800, len(previews)*86), '#292b2e')
from PIL import ImageDraw
draw = ImageDraw.Draw(sheet)
for row, (label, frames) in enumerate(previews):
    draw.text((8,row*86+4),label,fill='white')
    for index,frame in enumerate(frames):
        tile = frame.resize((56,56),Image.Resampling.NEAREST)
        sheet.alpha_composite(tile,(8+index*64,row*86+22))
sheet.convert('RGB').save(out/'all-frames.png')
(out/'inspection.json').write_text(json.dumps({'textures':report,'warnings':warnings},indent=2)+'\n')
print('Imported 5 images; backup:',backup)
print('Checked',len(report),'animation sheets. Warnings:',warnings)
print('Preview:',out/'all-frames.png')
