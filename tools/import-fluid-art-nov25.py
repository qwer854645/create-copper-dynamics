"""Import supplied fluid artwork verbatim, preserving existing animation metadata."""
from datetime import datetime
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
from PIL import Image

root = Path(__file__).resolve().parents[1]
source = Path('C:/Users/Administrator/Downloads') / '\u65b0\u5efa\u6587\u4ef6\u5939'
textures = root / 'src/main/resources/assets/ccd/textures'
out = root / 'outputs/fluid-art-nov25'
out.mkdir(parents=True, exist_ok=True)
pairs = []
for folder in sorted(p for p in source.iterdir() if p.is_dir()):
    for name in ['still.png', 'flow.png']:
        pairs.append((folder / name, textures / 'block/fluid' / folder.name / name))
for name in ['quicksand_still.png', 'quicksand_flow.png', 'haunting_bucket.png']:
    pairs.append((source / name, textures / ('item' if 'bucket' in name else 'block') / name))
for supplied, target in pairs:
    assert target.exists(), target
    assert Image.open(supplied).size == Image.open(target).size, supplied
    duplicate = supplied.with_name(supplied.stem + ' (1).png')
    if duplicate.exists():
        assert duplicate.read_bytes() == supplied.read_bytes(), duplicate
backup = out / ('before-import-' + datetime.now().strftime('%Y%m%d-%H%M%S') + '.zip')
with ZipFile(backup, 'w', ZIP_DEFLATED) as archive:
    for _, target in pairs:
        archive.write(target, str(target.relative_to(root)))
        meta = target.with_suffix('.png.mcmeta')
        if meta.exists():
            archive.write(meta, str(meta.relative_to(root)))
changed = 0
for supplied, target in pairs:
    if supplied.read_bytes() != target.read_bytes():
        target.write_bytes(supplied.read_bytes())
        changed += 1
    assert supplied.read_bytes() == target.read_bytes()
print(f'Imported {len(pairs)} images verbatim; {changed} changed. Backup: {backup}')
