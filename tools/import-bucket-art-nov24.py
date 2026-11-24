"""Import three user-provided 16x16 bucket sprites without changing pixels or alpha."""
from pathlib import Path
import shutil
from PIL import Image,ImageDraw
root=Path(__file__).resolve().parents[1]
source=Path(r'C:\Users\Administrator\Downloads')
target=root/'src/main/resources/assets/ccd/textures/item'
out=root/'outputs/bucket-art-nov24';out.mkdir(parents=True,exist_ok=True)
names=['smoking_fluid_bucket','conduit_energy_fluid_bucket','corrupting_fluid_bucket']
preview=Image.new('RGBA',(768,285),'#e5e8e2')
for i,name in enumerate(names):
    src=source/(name+'.png');dst=target/src.name
    image=Image.open(src);assert image.size==(16,16) and image.mode=='RGBA'
    backup=out/'backup'/src.name
    if dst.exists() and not backup.exists():backup.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(dst,backup)
    shutil.copy2(src,dst);assert src.read_bytes()==dst.read_bytes()
    enlarged=image.resize((256,256),Image.Resampling.NEAREST)
    preview.paste(enlarged,(i*256,25),enlarged)
    ImageDraw.Draw(preview).text((i*256+5,5),name,fill='#303535')
preview.save(out/'preview.png')
print('Imported exact smoking, conduit-energy and corrupting bucket sprites; backups and preview saved.')
