import json
from pathlib import Path

root=Path(__file__).resolve().parents[1]
for locale,title in [('zh_cn','批量喷砂'),('en_us','Bulk Sandblasting')]:
    path=root/f'src/main/resources/assets/ccd/lang/{locale}.json'
    data=json.loads(path.read_text(encoding='utf-8'))
    data['ccd.recipe.sandblasting']=title
    path.write_text(json.dumps(data,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
