"""Apply the December Ponder review text to bundled scenes and language entries."""
import json
from pathlib import Path

root = Path(__file__).resolve().parents[1] / 'src/main/resources/assets/ccd'
atomizer = {
    'fluid_atomizer_1': [
        ('动力与气流', 'Rotation and Air Flow'),
        ('鼓风机利用旋转动力产生气流', 'Encased Fans use Rotational Force to create air currents'),
        ('流体雾化器同样需要旋转动力来产生气流', 'Fluid Atomizers also require Rotational Force to create air currents'),
        ('提高转速可以延长气流的作用距离', 'Higher rotational speeds increase the reach of the air current'),
        ('流体雾化器始终向前吹出气流，不受旋转方向影响', 'Fluid Atomizers always blow air forwards, regardless of the direction of rotation'),
    ],
    'fluid_atomizer_2': [
        ('使用流体加工', 'Processing with Fluids'),
        ('手持流体容器右击，为流体雾化器添加加工介质', 'Right-click with a fluid container to supply the Fluid Atomizer with a processing medium'),
        ('缠魂流体和烟熏流体分别用于缠魂加工和烟熏加工', 'Soul Fluid is used for haunting, while Smoking Fluid is used for smoking'),
    ],
}
merge = [
    ('合并非订单包裹', 'Combining Packages without an Order'),
    ('流体理包机也可以合并不属于订单的包裹', 'Packages without an order can also be combined by a Fluid Repackager'),
    ('将地址相同的物品包裹和铜包裹放入理包机背后的容器', 'Place Item Packages and Copper Packages with the same address in the container behind it'),
    ('其中的物品和流体会合并为黄铜包裹，并保留收件地址', 'Their items and fluids are combined into a Brass Package, keeping the delivery address'),
    ('不同订单或不同地址的包裹会分别处理', 'Packages from different orders or with different addresses are kept separate'),
]
for name, texts in atomizer.items():
    path = root / f'ponder/imported/{name}.json'
    data = json.loads(path.read_text(encoding='utf-8'))
    data['title'] = dict(zip(('zh_cn', 'en_us'), texts[0]))
    steps = [step for step in data['steps'] if step.get('type') == 'text']
    assert len(steps) == len(texts) - 1
    for step, text in zip(steps, texts[1:]):
        step['text'] = dict(zip(('zh_cn', 'en_us'), text))
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
for column, locale in enumerate(('zh_cn', 'en_us')):
    path = root / f'lang/{locale}.json'
    data = json.loads(path.read_text(encoding='utf-8'))
    data['ccd.ponder.infinite_vault.text_5'] = ('注满后，使用动力泵即可持续抽取流体，液面不再下降', 'Once filled, use a pump to extract fluid indefinitely without lowering the level')[column]
    for name, texts in atomizer.items():
        for i, text in enumerate(texts):
            suffix = 'header' if i == 0 else f'text_{i}'
            data[f'ccd.ponder.exported_{name}.{suffix}'] = text[column]
    for i, text in enumerate(merge):
        suffix = 'header' if i == 0 else f'text_{i}'
        data[f'ccd.ponder.merging_fluid_packages.{suffix}'] = text[column]
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
