"""Restore native item rod faces only, preserving the supplied head and shell."""
from pathlib import Path
from zipfile import ZipFile,ZIP_DEFLATED
from datetime import datetime

root=Path(__file__).resolve().parents[1]
target=root/'src/main/resources/assets/ccd/models/block/tank_blaze_burner/item_blaze.obj'
jar=next((Path.home()/'.gradle/caches/modules-2/files-2.1/com.simibubi.create/create-1.21.1/6.0.10-280').rglob('*slim.jar'))
out=root/'outputs/tank-burner-item-rods'
out.mkdir(parents=True,exist_ok=True)
with ZipFile(out/('before-'+datetime.now().strftime('%Y%m%d-%H%M%S')+'.zip'),'w',ZIP_DEFLATED) as backup:
    backup.write(target,target.name)
with ZipFile(jar) as archive:
    native=archive.read('assets/create/models/block/blaze_burner/item.obj').decode().splitlines()
current=target.read_text().splitlines()
# Restored faces use the exact existing native vertex/UV/normal indices.
for prefix in ['v ','vt ','vn ']:
    assert [line for line in current if line.startswith(prefix)]==[line for line in native if line.startswith(prefix)]
groups={}
group=None
for line in native:
    if line.startswith('o '):group=line[2:]
    if line.startswith('f ') and group in ['cube2','cube3']:groups.setdefault(group,[]).append(line)
result=[]
group=None
for line in current:
    if line.startswith('o '):group=line[2:]
    if line.startswith('f ') and group in groups:continue
    result.append(line)
    if line.startswith('usemtl ') and group in groups:result.extend(groups[group])
target.write_text('\n'.join(result)+'\n')
print('Restored native rod faces:',{group:len(faces) for group,faces in groups.items()})
