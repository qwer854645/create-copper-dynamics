"""Keep player-facing names aligned with registered item names and configuration labels."""
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1]
assets = root / 'src/main/resources/assets/ccd'
replacements = {
    'zh_cn': {
        '缓冲泵': '缓存泵', '重打包机': '流体理包机', '拓展端口': '扩展端口',
        '缠魂流体': '缠魂熔火', '烟熏流体': '熏制热油',
        '储罐烈焰人能': '储罐烈焰人燃烧室能', '储罐燃烧室': '储罐烈焰人燃烧室',
        '新场景 - three_way_valve': '红石三通阀门',
    },
    'en_us': {
        'Mechanical Fluid Arm': 'Mechanical Pipetting Arm',
        'Fluid Arms': 'Mechanical Pipetting Arms', 'Fluid Arm': 'Mechanical Pipetting Arm',
        'Soul Fluid': 'Molten Soulfire', 'Smoking Fluid': 'Hot Smoking Oil',
        'Super Lava': 'Superheated Lava', 'Water Supply Box': 'Conduit Box',
        'Vertical Turning Booster Pump': 'Perpendicular Turning Booster Pump',
        'Wire Mesh Lava Cage': 'Copper Lava Grate',
        'Three-Way Fluid Valve': 'Redstone Three-Way Valve',
        'Using a Redstone Pump': 'Using a Redstone Bidirectional Mechanical Pump',
    },
}
def normalize(text, locale):
    for old, new in replacements[locale].items():
        text = text.replace(old, new)
    return text

for locale in replacements:
    path = assets / f'lang/{locale}.json'
    original = path.read_text(encoding='utf-8')
    data = json.loads(original)
    changes = {k: normalize(v, locale) for k, v in data.items()}
    for key in data:
        if key.startswith('ccd.configuration.content.') and not key.endswith('.tooltip'):
            ident = key.split('.')[-1]
            name = changes.get('block.ccd.'+ident, changes.get('item.ccd.'+ident))
            if name:
                changes[key] = name
    if locale == 'en_us':
        changes['block.ccd.fluid_hatch.tooltip.summary'] = 'Provides _fluid container_ and _Mechanical Pipetting Arm_ access to storage.'
    for key, value in changes.items():
        if value != data[key]:
            original = original.replace(json.dumps(key)+': '+json.dumps(data[key], ensure_ascii=False), json.dumps(key)+': '+json.dumps(value, ensure_ascii=False))
    path.write_text(original, encoding='utf-8', newline='\n')

for path in (assets / 'ponder/imported').glob('*.json'):
    original = path.read_text(encoding='utf-8')
    data = json.loads(original)
    for field in [data['title']] + [s['text'] for s in data['steps'] if s['type'] == 'text']:
        if isinstance(field, dict):
            for locale in replacements:
                if locale in field:
                    old = field[locale]
                    new = normalize(old, locale)
                    if old != new:
                        original = original.replace(json.dumps(old, ensure_ascii=False), json.dumps(new, ensure_ascii=False))
    path.write_text(original, encoding='utf-8', newline='\n')

# English storyboard fallbacks must agree with en_us, including development mode.
path = root / 'src/main/java/dev/ccd/client/ponder/CCDPonderScenes.java'
original = path.read_text(encoding='utf-8')
for old, new in replacements['en_us'].items():
    original = original.replace(old, new)
path.write_text(original, encoding='utf-8', newline='\n')
