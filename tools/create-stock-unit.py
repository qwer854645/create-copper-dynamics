"""Unit glyphs matching Create's stock keeper digit atlas (derived m, authored B)."""
from pathlib import Path
from zipfile import ZipFile
from PIL import Image

root=Path(__file__).resolve().parents[1]
jar=next((Path.home()/'.gradle/caches/modules-2/files-2.1/com.simibubi.create/create-1.21.1/6.0.10-280').rglob('*-slim.jar'))
import io
with ZipFile(jar) as z:
    atlas=Image.open(io.BytesIO(z.read('assets/create/textures/gui/stock_keeper.png'))).convert('RGBA')
# Original m is a 7x8 glyph at offset 70 in NUMBERS, copied without scaling.
unit=Image.new('RGBA',(13,8))
unit.paste(atlas.crop((118,176,125,184)),(0,0))
mask=['11110','10001','10001','11110','10001','10001','11110']
for y,row in enumerate(mask):
    for x,value in enumerate(row):
        if value=='1':unit.putpixel((8+x,y+1),(74,45,49,255))
for y,row in enumerate(mask):
    for x,value in enumerate(row):
        if value=='1':unit.putpixel((7+x,y),(248,248,236,255) if y else (228,221,206,255))
target=root/'src/main/resources/assets/ccd/textures/gui/stock_amount_mb.png'
target.parent.mkdir(parents=True,exist_ok=True);unit.save(target)
unit.resize((260,160),Image.Resampling.NEAREST).save(root/'outputs/stock-unit-preview.png')
