"""Import the user's rare copper package model and texture without changing UVs."""
from pathlib import Path
from zipfile import ZipFile
import json

root=Path(__file__).resolve().parents[1]
assets=root/'src/main/resources/assets/ccd'
with ZipFile('C:/Users/Administrator/Downloads/native_package_copper_lemon.zip') as archive:
    model=archive.read('native_package_copper_lemon.json')
    texture=archive.read('native_package_copper_lemon.png')
    (assets/'models/item/copper_package_lemon.json').write_bytes(model)
    (assets/'textures/block/native_package_copper_lemon.png').write_bytes(texture)
for locale in ['zh_cn','en_us']:
    path=assets/f'lang/{locale}.json'
    data=json.loads(path.read_text(encoding='utf-8'))
    data['item.ccd.copper_package_lemon']='柠檬铜包裹' if locale=='zh_cn' else 'Lemon Copper Package'
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
path=root/'src/main/resources/data/create/tags/item/packages.json'
data=json.loads(path.read_text())
if 'ccd:copper_package_lemon' not in data['values']:data['values'].append('ccd:copper_package_lemon')
path.write_text(json.dumps(data,indent=2)+'\n')
print('Imported original lemon package model/texture and registered package tag')
